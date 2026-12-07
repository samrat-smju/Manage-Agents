package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.KnowledgeEntry
import com.example.model.Order
import com.example.model.Product
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class CeoCommandPlan(
    val department: String,
    val assignedAgents: List<String>,
    val executionSummary: String,
    val agentDialogue: List<String>,
    val requiresApproval: Boolean,
    val approvalTitle: String,
    val approvalPreview: String,
    val riskLevel: String,
    val providerUsed: String
)

data class TrainingParseResult(
    val targetAgents: List<String>,
    val instructionType: String,
    val title: String,
    val normalizedRule: String,
    val explanation: String
)

data class InboxAiSuggestion(
    val detectedLanguage: String,
    val intent: String,
    val matchedProductId: String,
    val matchedProductName: String,
    val suggestedReply: String,
    val needsEscalation: Boolean,
    val draftOrderDetected: Boolean,
    val draftCustomerPhone: String,
    val draftAddress: String,
    val draftQuantity: Int
)

data class TrendResearchOutput(
    val ideaTitle: String,
    val whyTrending: String,
    val targetAudience: String,
    val estimatedDemand: String,
    val competitorActivity: String,
    val marketingOpportunity: String,
    val suggestedContent: String,
    val estimatedDifficulty: String,
    val potentialRisks: String,
    val nextAction: String,
    val verifiedBasis: String,
    val aiPredictionsNote: String
)

data class DailyCeoReportOutput(
    val title: String,
    val summary: String,
    val verifiedFacts: String,
    val aiPredictions: String,
    val priorities: String
)

class ThizAiEngine {
    private fun createStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 4096
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val imageGenModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, "gemini-4-hydrogen") }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, "gemini-3.5-flash-lite") }
    }

    private suspend fun streamJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptText: String,
        attachedBitmap: Bitmap? = null
    ): Pair<JSONObject, String> {
        return runWithFallback(primary, fallback) { model, modelId ->
            val buf = StringBuilder()
            val flow = if (attachedBitmap != null) {
                model.generateContentStream(
                    content {
                        image(attachedBitmap)
                        text(promptText)
                    }
                )
            } else {
                model.generateContentStream(promptText)
            }
            flow.collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            val raw = buf.toString()
            if (raw.isBlank()) throw IllegalStateException("Model returned empty response.")
            JSONObject(raw) to modelId
        }
    }

    suspend fun orchestrateCeoCommand(
        command: String,
        products: List<Product>,
        orders: List<Order>,
        knowledge: List<KnowledgeEntry>,
        dhakaDelivery: Double,
        outsideDelivery: Double
    ): CeoCommandPlan {
        val schema = Schema.obj(
            properties = mapOf(
                "department" to Schema.string("Primary department selected"),
                "assignedAgents" to Schema.array(Schema.string(), "2-4 specialized THIZ agents assigned"),
                "executionSummary" to Schema.string("Clear actionable execution result grounded in live THIZ data"),
                "agentDialogue" to Schema.array(Schema.string(), "Short inter-agent coordination messages"),
                "requiresApproval" to Schema.boolean("True if action publishes posts, changes prices, gives discounts, or confirms uncertain orders"),
                "approvalTitle" to Schema.string("Short title for approval card if required"),
                "approvalPreview" to Schema.string("Exact draft content for owner review"),
                "riskLevel" to Schema.enumeration(listOf("LOW", "MEDIUM", "HIGH"), "Risk level")
            )
        )
        val primary = createStructuredModel("gemini-4-hydrogen", ThinkingLevel.LOW, schema)
        val fallback = createStructuredModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, schema)

        val catalogBrief = products.take(15).joinToString("\n") {
            "- [${it.id}] ${it.name} (SKU: ${it.sku}) | Price: ${it.effectivePrice} BDT | Stock: ${it.availableQty} (${it.status})"
        }.ifBlank { "No products in catalog yet." }

        val orderBrief = orders.take(10).joinToString("\n") {
            "- ${it.orderNumber}: ${it.customerName} | ${it.productName} x${it.quantity} | Total ${it.totalAmount} BDT | Status: ${it.status}"
        }.ifBlank { "No orders recorded yet." }

        val rulesBrief = knowledge.take(12).joinToString("\n") {
            "- [${it.instructionType}] ${it.title}: ${it.content}"
        }.ifBlank { "No custom training rules yet." }

        val prompt = """
            You are the Level-1 CEO Agent Orchestrator of THIZ AI Business Management System.
            Analyze the owner's command and coordinate the 4-level THIZ AI company.
            NEVER invent fake products, sales figures, or prices. Use ONLY the live database below.
            Delivery policy: Inside Dhaka $dhakaDelivery BDT, Outside Dhaka $outsideDelivery BDT.

            LIVE PRODUCTS:
            $catalogBrief

            RECENT ORDERS:
            $orderBrief

            OWNER INSTRUCTIONS & KNOWLEDGE BASE:
            $rulesBrief

            OWNER COMMAND:
            "$command"
        """.trimIndent()

        val (json, providerUsed) = streamJson(primary, fallback, prompt)
        val agentsArr = json.optJSONArray("assignedAgents")
        val dialogueArr = json.optJSONArray("agentDialogue")
        return CeoCommandPlan(
            department = json.optString("department", "Executive"),
            assignedAgents = (0 until (agentsArr?.length() ?: 0)).map { agentsArr!!.getString(it) },
            executionSummary = json.optString("executionSummary", ""),
            agentDialogue = (0 until (dialogueArr?.length() ?: 0)).map { dialogueArr!!.getString(it) },
            requiresApproval = json.optBoolean("requiresApproval", false),
            approvalTitle = json.optString("approvalTitle", ""),
            approvalPreview = json.optString("approvalPreview", ""),
            riskLevel = json.optString("riskLevel", "LOW"),
            providerUsed = providerUsed
        )
    }

    suspend fun parseTrainingCorrection(feedback: String): TrainingParseResult {
        val schema = Schema.obj(
            properties = mapOf(
                "targetAgents" to Schema.array(Schema.string(), "Names of THIZ agents this rule applies to"),
                "instructionType" to Schema.enumeration(listOf("PERMANENT", "ONE_TIME", "FACT", "POLICY")),
                "title" to Schema.string("Short 3-6 word rule title"),
                "normalizedRule" to Schema.string("Clear reusable instruction for future agent execution"),
                "explanation" to Schema.string("Brief confirmation of what the workforce learned")
            )
        )
        val primary = createStructuredModel("gemini-4-hydrogen", ThinkingLevel.LOW, schema)
        val fallback = createStructuredModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, schema)

        val prompt = """
            You are the THIZ AI Workforce Training Coordinator.
            Convert the owner's natural-language correction into a structured instruction.
            Distinguish PERMANENT business preferences from ONE_TIME feedback.
            Owner correction: "$feedback"
        """.trimIndent()

        val (json, _) = streamJson(primary, fallback, prompt)
        val arr = json.optJSONArray("targetAgents")
        return TrainingParseResult(
            targetAgents = (0 until (arr?.length() ?: 0)).map { arr!!.getString(it) },
            instructionType = json.optString("instructionType", "PERMANENT"),
            title = json.optString("title", "Owner Training Rule"),
            normalizedRule = json.optString("normalizedRule", feedback),
            explanation = json.optString("explanation", "Saved to THIZ Knowledge Base.")
        )
    }

    suspend fun generateInboxSuggestion(
        customerMessage: String,
        products: List<Product>,
        knowledge: List<KnowledgeEntry>,
        dhakaDelivery: Double,
        outsideDelivery: Double,
        customerImage: Bitmap? = null
    ): InboxAiSuggestion {
        val schema = Schema.obj(
            properties = mapOf(
                "detectedLanguage" to Schema.string("Bangla, English, or Banglish"),
                "intent" to Schema.string("PRICE_INQUIRY, STOCK_CHECK, ORDER_REQUEST, DELIVERY_INFO, COMPLAINT, or GENERAL"),
                "matchedProductId" to Schema.string("Exact product ID from catalog or empty string if uncertain"),
                "matchedProductName" to Schema.string("Matched product name or empty string"),
                "suggestedReply" to Schema.string("Short, friendly, natural reply in customer's language using ONLY live catalog facts"),
                "needsEscalation" to Schema.boolean("True if complaint, refund dispute, or product uncertain"),
                "draftOrderDetected" to Schema.boolean("True if customer provided order intent + phone or address"),
                "draftCustomerPhone" to Schema.string("Extracted phone number or empty"),
                "draftAddress" to Schema.string("Extracted address or empty"),
                "draftQuantity" to Schema.integer("Extracted quantity, default 1")
            )
        )
        val primary = createStructuredModel("gemini-4-hydrogen", ThinkingLevel.LOW, schema)
        val fallback = createStructuredModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, schema)

        val catalog = products.joinToString("\n") {
            "ID=${it.id} | Name=${it.name} | SKU=${it.sku} | Price=${it.effectivePrice} BDT | Available=${it.availableQty} (${it.status}) | Keywords=${it.keywords}"
        }.ifBlank { "Catalog is currently empty." }

        val policies = knowledge.take(8).joinToString("\n") { "- ${it.title}: ${it.content}" }

        val prompt = """
            You are the THIZ Customer Service & Product Identification Agent.
            Reply in the same language/style as the customer (Bangla, English, or Banglish).
            Keep replies short, warm, accurate, and NEVER invent prices, discounts, or stock.
            If uncertain or multiple items match, ask a short clarification and set needsEscalation=true.
            Delivery charges: Inside Dhaka $dhakaDelivery BDT, Outside Dhaka $outsideDelivery BDT.

            LIVE THIZ CATALOG:
            $catalog

            BUSINESS RULES:
            $policies

            CUSTOMER MESSAGE:
            "$customerMessage"
        """.trimIndent()

        val (json, _) = streamJson(primary, fallback, prompt, customerImage)
        return InboxAiSuggestion(
            detectedLanguage = json.optString("detectedLanguage", "Banglish"),
            intent = json.optString("intent", "INQUIRY"),
            matchedProductId = json.optString("matchedProductId", ""),
            matchedProductName = json.optString("matchedProductName", ""),
            suggestedReply = json.optString("suggestedReply", ""),
            needsEscalation = json.optBoolean("needsEscalation", false),
            draftOrderDetected = json.optBoolean("draftOrderDetected", false),
            draftCustomerPhone = json.optString("draftCustomerPhone", ""),
            draftAddress = json.optString("draftAddress", ""),
            draftQuantity = json.optInt("draftQuantity", 1).coerceAtLeast(1)
        )
    }

    suspend fun generateTrendResearch(
        topic: String,
        products: List<Product>,
        orders: List<Order>
    ): TrendResearchOutput {
        val schema = Schema.obj(
            properties = mapOf(
                "ideaTitle" to Schema.string(),
                "whyTrending" to Schema.string(),
                "targetAudience" to Schema.string(),
                "estimatedDemand" to Schema.string(),
                "competitorActivity" to Schema.string(),
                "marketingOpportunity" to Schema.string(),
                "suggestedContent" to Schema.string(),
                "estimatedDifficulty" to Schema.string(),
                "potentialRisks" to Schema.string(),
                "nextAction" to Schema.string(),
                "verifiedBasis" to Schema.string("Verified facts from THIZ catalog and orders"),
                "aiPredictionsNote" to Schema.string("Clearly labeled AI predictions vs unverified estimates")
            )
        )
        val primary = createStructuredModel("gemini-4-hydrogen", ThinkingLevel.LOW, schema)
        val fallback = createStructuredModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, schema)

        val prompt = """
            You are the THIZ Research & Growth Department Manager focusing on Bangladesh online retail & Facebook commerce.
            Research query: "$topic"
            Current THIZ products count: ${products.size}. Categories: ${products.map { it.category }.distinct().joinToString()}.
            Current orders count: ${orders.size}.
            CRITICAL: Never fabricate exact search volume numbers or competitor sales. Clearly separate verified internal data from AI market predictions.
        """.trimIndent()

        val (json, _) = streamJson(primary, fallback, prompt)
        return TrendResearchOutput(
            ideaTitle = json.optString("ideaTitle"),
            whyTrending = json.optString("whyTrending"),
            targetAudience = json.optString("targetAudience"),
            estimatedDemand = json.optString("estimatedDemand"),
            competitorActivity = json.optString("competitorActivity"),
            marketingOpportunity = json.optString("marketingOpportunity"),
            suggestedContent = json.optString("suggestedContent"),
            estimatedDifficulty = json.optString("estimatedDifficulty"),
            potentialRisks = json.optString("potentialRisks"),
            nextAction = json.optString("nextAction"),
            verifiedBasis = json.optString("verifiedBasis"),
            aiPredictionsNote = json.optString("aiPredictionsNote")
        )
    }

    suspend fun generateDailyCeoReport(
        products: List<Product>,
        orders: List<Order>,
        openConversations: Int,
        pendingApprovals: Int
    ): DailyCeoReportOutput {
        val schema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string(),
                "summary" to Schema.string("Executive 10-point daily briefing"),
                "verifiedFacts" to Schema.string("Actual realized orders, revenue, stock counts"),
                "aiPredictions" to Schema.string("Estimated profit margins, demand forecast"),
                "priorities" to Schema.string("Top 3 priorities for tomorrow")
            )
        )
        val primary = createStructuredModel("gemini-4-hydrogen", ThinkingLevel.LOW, schema)
        val fallback = createStructuredModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, schema)

        val totalSales = orders.filter { it.status != "CANCELLED" && it.status != "RETURNED" }.sumOf { it.totalAmount }
        val deliveredSales = orders.filter { it.status == "DELIVERED" }.sumOf { it.totalAmount }
        val lowStock = products.filter { it.availableQty < 5L }.joinToString { "${it.name} (${it.availableQty})" }

        val prompt = """
            Generate the THIZ Daily CEO Business Report.
            VERIFIED METRICS:
            - Total catalog items: ${products.size}
            - Low/out of stock items: ${lowStock.ifBlank { "None" }}
            - Total orders: ${orders.size}
            - Gross non-cancelled order value: $totalSales BDT
            - Delivered revenue: $deliveredSales BDT
            - Open customer conversations: $openConversations
            - Pending owner approvals: $pendingApprovals
            Distinguish verified financial figures from estimates.
        """.trimIndent()

        val (json, _) = streamJson(primary, fallback, prompt)
        return DailyCeoReportOutput(
            title = json.optString("title", "THIZ Daily CEO Briefing"),
            summary = json.optString("summary"),
            verifiedFacts = json.optString("verifiedFacts"),
            aiPredictions = json.optString("aiPredictions"),
            priorities = json.optString("priorities")
        )
    }

    suspend fun generateMarketingCaption(
        product: Product,
        campaignType: String,
        feedback: String,
        trainingRules: List<KnowledgeEntry>
    ): String {
        val primary = createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
        val fallback = createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
        val rules = trainingRules.filter { it.instructionType == "PERMANENT" || it.instructionType == "POLICY" }
            .joinToString("\n") { "- ${it.content}" }

        val prompt = """
            Write a high-converting Facebook Business Page caption for THIZ.
            Product: ${product.name} (SKU: ${product.sku})
            Price: ${product.effectivePrice} BDT (Original: ${product.sellingPrice} BDT)
            Description: ${product.description}
            Delivery: ${product.deliveryInfo}
            Campaign Type: $campaignType
            Extra Owner Direction: ${feedback.ifBlank { "None" }}
            Permanent Brand Rules:
            ${rules.ifBlank { "Keep it clean, trustworthy, and clear." }}
            Include a friendly Bangla/English hybrid hook, key benefits, actual price, and clear Inbox/Order CTA.
        """.trimIndent()

        return runWithFallback(primary, fallback) { model, _ ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString().trim()
        }
    }

    suspend fun generateMarketingVisual(
        product: Product,
        campaignType: String,
        creativeFeedback: String,
        referenceProductBitmap: Bitmap?,
        trainingRules: List<KnowledgeEntry>
    ): Bitmap {
        val rulesText = trainingRules.filter { it.instructionType == "PERMANENT" }
            .joinToString("; ") { it.content }

        val prompt = buildString {
            append("Create a clean, commercial Facebook marketing advertisement visual for THIZ. ")
            append("Campaign style: $campaignType. ")
            append("Product: ${product.name}. ")
            if (referenceProductBitmap != null) {
                append("STRICT PRESERVATION RULE: Keep the exact uploaded product from the input image unchanged in shape, proportions, colors, and details; only compose a realistic studio backdrop, natural shadows, and clean promotional framing around the actual product. ")
            }
            if (creativeFeedback.isNotBlank()) {
                append("Owner revision instructions: $creativeFeedback. ")
            }
            if (rulesText.isNotBlank()) {
                append("Permanent visual preferences: $rulesText. ")
            }
            append("Avoid cluttered text walls; keep product as the focal hero.")
        }

        return withTimeout(60_000L) {
            val response = if (referenceProductBitmap != null) {
                imageGenModel.generateContent(
                    content {
                        image(referenceProductBitmap)
                        text(prompt)
                    }
                )
            } else {
                imageGenModel.generateContent(prompt)
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: throw IllegalStateException("Image model returned no image output.")
        }
    }

    suspend fun askSingleAgent(
        agentName: String,
        department: String,
        role: String,
        instructions: String,
        question: String
    ): String {
        val primary = createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
        val fallback = createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
        val prompt = """
            You are $agentName in the $department department of THIZ.
            Role: $role
            Active Instructions: $instructions
            Respond concisely and operationally to the owner's message: "$question"
        """.trimIndent()
        return runWithFallback(primary, fallback) { model, _ ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { buf.append(it.text.orEmpty()) }
            buf.toString().trim()
        }
    }

    private companion object {
        const val TAG = "ThizAiEngine"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }
}
