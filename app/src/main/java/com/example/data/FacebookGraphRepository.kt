package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.security.KeyStore
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class FacebookPageInfo(
    val pageId: String,
    val pageName: String,
    val fanCount: Int,
    val category: String,
    val pictureUrl: String?,
    val recentPosts: List<FacebookPostSummary>
)

data class FacebookPostSummary(
    val id: String,
    val message: String,
    val createdTime: String
)

class FacebookGraphRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("thiz_fb_secure_store", Context.MODE_PRIVATE)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private fun getOrCreateAesKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    fun saveEncryptedPageToken(pageId: String, accessToken: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateAesKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(accessToken.toByteArray(Charsets.UTF_8))
        prefs.edit()
            .putString(KEY_PAGE_ID, pageId.trim())
            .putString(KEY_TOKEN_CIPHER, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .putString(KEY_TOKEN_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
            .commit()
    }

    fun getDecryptedPageToken(): Pair<String, String>? {
        val pageId = prefs.getString(KEY_PAGE_ID, null) ?: return null
        val cipherB64 = prefs.getString(KEY_TOKEN_CIPHER, null) ?: return null
        val ivB64 = prefs.getString(KEY_TOKEN_IV, null) ?: return null
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateAesKey(), GCMParameterSpec(128, iv))
            val plain = String(cipher.doFinal(Base64.decode(cipherB64, Base64.NO_WRAP)), Charsets.UTF_8)
            pageId to plain
        } catch (_: Exception) {
            null
        }
    }

    fun clearToken() {
        prefs.edit().clear().commit()
    }

    fun hasStoredToken(): Boolean = getDecryptedPageToken() != null

    suspend fun verifyAndFetchPageInfo(pageId: String, accessToken: String): Result<FacebookPageInfo> =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://graph.facebook.com/v21.0/${pageId.trim()}" +
                    "?fields=id,name,fan_count,category,picture{url}&access_token=${accessToken.trim()}"
                val req = Request.Builder().url(url).get().build()
                httpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    val json = JSONObject(body)
                    if (!resp.isSuccessful || json.has("error")) {
                        val errMsg = json.optJSONObject("error")?.optString("message")
                            ?: "Meta Graph API HTTP ${resp.code}"
                        return@withContext Result.failure(IllegalStateException(errMsg))
                    }
                    val posts = fetchRecentPostsInternal(pageId.trim(), accessToken.trim())
                    val picUrl = json.optJSONObject("picture")?.optJSONObject("data")?.optString("url")
                    Result.success(
                        FacebookPageInfo(
                            pageId = json.optString("id", pageId),
                            pageName = json.optString("name", "THIZ"),
                            fanCount = json.optInt("fan_count", 0),
                            category = json.optString("category", "Business Page"),
                            pictureUrl = picUrl,
                            recentPosts = posts
                        )
                    )
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun fetchRecentPostsInternal(pageId: String, accessToken: String): List<FacebookPostSummary> {
        return try {
            val url = "https://graph.facebook.com/v21.0/$pageId/posts?fields=id,message,created_time&limit=5&access_token=$accessToken"
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val json = JSONObject(resp.body?.string().orEmpty())
                val arr = json.optJSONArray("data") ?: return emptyList()
                (0 until arr.length()).map { i ->
                    val obj = arr.getJSONObject(i)
                    FacebookPostSummary(
                        id = obj.optString("id"),
                        message = obj.optString("message", "(Media post)"),
                        createdTime = obj.optString("created_time")
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun publishPagePost(message: String): Result<String> = withContext(Dispatchers.IO) {
        val creds = getDecryptedPageToken()
            ?: return@withContext Result.failure(IllegalStateException("Facebook Page token not connected."))
        try {
            val form = FormBody.Builder()
                .add("message", message)
                .add("access_token", creds.second)
                .build()
            val req = Request.Builder()
                .url("https://graph.facebook.com/v21.0/${creds.first}/feed")
                .post(form)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                if (!resp.isSuccessful || json.has("error")) {
                    val errMsg = json.optJSONObject("error")?.optString("message")
                        ?: "Publish failed (HTTP ${resp.code})"
                    return@withContext Result.failure(IllegalStateException(errMsg))
                }
                Result.success(json.optString("id", "published"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private companion object {
        const val KEY_ALIAS = "thiz_fb_token_aes_key"
        const val KEY_PAGE_ID = "fb_page_id"
        const val KEY_TOKEN_CIPHER = "fb_token_cipher"
        const val KEY_TOKEN_IV = "fb_token_iv"
    }
}
