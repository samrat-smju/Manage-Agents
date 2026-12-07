package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.*
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ThizRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Owner must be signed in with Google before accessing THIZ data.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeCollection(
        uid: String,
        collectionName: String,
        mapper: (List<com.google.firebase.firestore.DocumentSnapshot>) -> List<T>
    ): Flow<List<T>> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid) { "Active user mismatch" }
        val path = "users/$uid/$collectionName"
        emitAll(
            userDoc(uid).collection(collectionName)
                .snapshots()
                .map { snapshot -> mapper(snapshot.documents) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeBusinessConfig(uid: String): Flow<BusinessConfig> = flow {
        requireUserId()
        val path = "users/$uid/businessConfig/main"
        emitAll(
            userDoc(uid).collection("businessConfig").document("main")
                .snapshots()
                .map { doc ->
                    doc.toObject(BusinessConfig::class.java, ServerTimestampBehavior.ESTIMATE)
                        ?: BusinessConfig(userId = uid)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeProducts(uid: String): Flow<List<Product>> =
        observeCollection(uid, "products") { docs ->
            docs.mapNotNull { it.toObject(Product::class.java, ServerTimestampBehavior.ESTIMATE) }
                .sortedBy { it.name.lowercase() }
        }

    fun observeStockMovements(uid: String): Flow<List<StockMovement>> =
        observeCollection(uid, "stockMovements") { docs ->
            docs.mapNotNull { it.toObject(StockMovement::class.java, ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeOrders(uid: String): Flow<List<Order>> =
        observeCollection(uid, "orders") { docs ->
            docs.mapNotNull { it.toObject(Order::class.java, ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeCustomers(uid: String): Flow<List<Customer>> =
        observeCollection(uid, "customers") { docs ->
            docs.mapNotNull { it.toObject(Customer::class.java, ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.totalSpent }
        }

    fun observeConversations(uid: String): Flow<List<Conversation>> =
        observeCollection(uid, "conversations") { docs ->
            docs.mapNotNull { it.toObject(Conversation::class.java, ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }

    fun observeMessages(uid: String, conversationId: String): Flow<List<ConversationMessage>> = flow {
        requireUserId()
        val path = "users/$uid/conversations/$conversationId/messages"
        emitAll(
            userDoc(uid).collection("conversations").document(conversationId)
                .collection("messages")
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull {
                        it.toObject(ConversationMessage::class.java, ServerTimestampBehavior.ESTIMATE)
                    }.sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAgents(uid: String): Flow<List<AiAgentRecord>> =
        observeCollection(uid, "agents") { docs ->
            docs.mapNotNull { it.toObject(AiAgentRecord::class.java, ServerTimestampBehavior.ESTIMATE) }
                .sortedWith(compareBy<AiAgentRecord> { it.level }.thenBy { it.department }.thenBy { it.name })
        }

    fun observeAgentLogs(uid: String): Flow<List<AgentLog>> =
        observeCollection(uid, "agentLogs") { docs ->
            docs.mapNotNull { it.toObject(AgentLog::class.java, ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeApprovals(uid: String): Flow<List<ApprovalItem>> =
        observeCollection(uid, "approvals") { docs ->
            docs.mapNotNull { it.toObject(ApprovalItem::class.java, ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeCampaigns(uid: String): Flow<List<MarketingCampaign>> =
        observeCollection(uid, "campaigns") { docs ->
            docs.mapNotNull { it.toObject(MarketingCampaign::class.java, ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeAutomations(uid: String): Flow<List<AutomationWorkflow>> =
        observeCollection(uid, "automations") { docs ->
            docs.mapNotNull { it.toObject(AutomationWorkflow::class.java, ServerTimestampBehavior.ESTIMATE) }
                .sortedBy { it.title }
        }

    fun observeKnowledge(uid: String): Flow<List<KnowledgeEntry>> =
        observeCollection(uid, "knowledge") { docs ->
            docs.mapNotNull { it.toObject(KnowledgeEntry::class.java, ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }

    fun observeReports(uid: String): Flow<List<BusinessReport>> =
        observeCollection(uid, "reports") { docs ->
            docs.mapNotNull { it.toObject(BusinessReport::class.java, ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    suspend fun ensureWorkspaceBootstrapped(): Result<Unit> = try {
        val uid = requireUserId()
        val configRef = userDoc(uid).collection("businessConfig").document("main")
        val configSnap = configRef.get().await()
        if (!configSnap.exists()) {
            configRef.set(
                mapOf(
                    "userId" to uid,
                    "businessName" to "THIZ",
                    "facebookPageName" to "THIZ",
                    "facebookPageId" to "",
                    "facebookStatus" to FacebookConnectionStatus.DISCONNECTED.name,
                    "dhakaDeliveryCharge" to 70.0,
                    "outsideDhakaDeliveryCharge" to 130.0,
                    "emergencyStop" to false,
                    "autoReplyEnabled" to true,
                    "darkMode" to true,
                    "activeProvider" to "Google Gemini (Firebase AI Logic)",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        val agentsCol = userDoc(uid).collection("agents")
        val existingAgents = agentsCol.limit(1).get().await()
        if (existingAgents.isEmpty) {
            val chunks = AiWorkforceCatalog.defaultWorkforce.chunked(25)
            for (chunk in chunks) {
                val batch = db.batch()
                for (seed in chunk) {
                    val doc = agentsCol.document(seed.id)
                    batch.set(
                        doc,
                        mapOf(
                            "userId" to uid,
                            "name" to seed.name,
                            "level" to seed.level,
                            "department" to seed.department,
                            "role" to seed.role,
                            "status" to AgentStatus.ACTIVE.name,
                            "currentTask" to "Ready for command",
                            "completedCount" to 0L,
                            "failedCount" to 0L,
                            "assignedProvider" to seed.assignedProvider,
                            "instructions" to seed.instructions,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/bootstrap")
        Result.failure(e)
    }

    suspend fun updateBusinessConfig(updates: Map<String, Any>): Result<Unit> = try {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("businessConfig").document("main")
        val payload = updates.toMutableMap().apply {
            put("updatedAt", FieldValue.serverTimestamp())
        }
        ref.update(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/businessConfig/main")
        Result.failure(e)
    }

    suspend fun saveProduct(product: Product): Result<String> = try {
        val uid = requireUserId()
        require(product.name.isNotBlank() && product.sku.isNotBlank()) { "Product name and SKU are required." }
        val col = userDoc(uid).collection("products")
        val isNew = product.id.isBlank()
        val ref = if (isNew) col.document() else col.document(product.id)
        val computedStatus = when {
            product.status == ProductStatus.DISCONTINUED.name -> ProductStatus.DISCONTINUED.name
            product.availableQty <= 0L -> ProductStatus.OUT_OF_STOCK.name
            product.availableQty < 5L -> ProductStatus.LOW_STOCK.name
            else -> ProductStatus.IN_STOCK.name
        }

        if (isNew) {
            val payload = mapOf(
                "userId" to uid,
                "sku" to product.sku.trim().take(64),
                "barcode" to product.barcode.trim().take(64),
                "name" to product.name.trim().take(160),
                "category" to product.category.ifBlank { "General" }.take(80),
                "description" to product.description.take(2000),
                "sellingPrice" to product.sellingPrice.coerceAtLeast(0.0),
                "costPrice" to product.costPrice.coerceAtLeast(0.0),
                "discountPrice" to product.discountPrice.coerceAtLeast(0.0),
                "availableQty" to product.availableQty.coerceAtLeast(0L),
                "soldQty" to product.soldQty.coerceAtLeast(0L),
                "reservedQty" to product.reservedQty.coerceAtLeast(0L),
                "status" to computedStatus,
                "keywords" to product.keywords.take(500),
                "deliveryInfo" to product.deliveryInfo.take(500),
                "imageUri" to product.imageUri?.take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
            logStockMovement(uid, ref.id, product.name, product.availableQty, "Initial stock", 0L, product.availableQty)
        } else {
            val payload = mapOf(
                "sku" to product.sku.trim().take(64),
                "barcode" to product.barcode.trim().take(64),
                "name" to product.name.trim().take(160),
                "category" to product.category.ifBlank { "General" }.take(80),
                "description" to product.description.take(2000),
                "sellingPrice" to product.sellingPrice.coerceAtLeast(0.0),
                "costPrice" to product.costPrice.coerceAtLeast(0.0),
                "discountPrice" to product.discountPrice.coerceAtLeast(0.0),
                "availableQty" to product.availableQty.coerceAtLeast(0L),
                "soldQty" to product.soldQty.coerceAtLeast(0L),
                "reservedQty" to product.reservedQty.coerceAtLeast(0L),
                "status" to computedStatus,
                "keywords" to product.keywords.take(500),
                "deliveryInfo" to product.deliveryInfo.take(500),
                "imageUri" to product.imageUri?.take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            ref.update(payload).await()
        }
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/products")
        Result.failure(e)
    }

    suspend fun adjustProductStock(product: Product, delta: Long, reason: String): Result<Unit> = try {
        val uid = requireUserId()
        val newQty = (product.availableQty + delta).coerceAtLeast(0L)
        val newStatus = when {
            product.status == ProductStatus.DISCONTINUED.name -> ProductStatus.DISCONTINUED.name
            newQty <= 0L -> ProductStatus.OUT_OF_STOCK.name
            newQty < 5L -> ProductStatus.LOW_STOCK.name
            else -> ProductStatus.IN_STOCK.name
        }
        userDoc(uid).collection("products").document(product.id).update(
            mapOf(
                "availableQty" to newQty,
                "status" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logStockMovement(uid, product.id, product.name, delta, reason, product.availableQty, newQty)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/products/${product.id}")
        Result.failure(e)
    }

    private suspend fun logStockMovement(
        uid: String,
        productId: String,
        productName: String,
        delta: Long,
        reason: String,
        prevQty: Long,
        newQty: Long
    ) {
        userDoc(uid).collection("stockMovements").document().set(
            mapOf(
                "userId" to uid,
                "productId" to productId,
                "productName" to productName.take(160),
                "delta" to delta,
                "reason" to reason.take(240),
                "previousQty" to prevQty.coerceAtLeast(0L),
                "newQty" to newQty.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun createOrder(order: Order): Result<String> = try {
        val uid = requireUserId()
        require(order.customerName.isNotBlank() && order.productName.isNotBlank() && order.quantity >= 1) {
            "Customer name, product, and valid quantity are required."
        }
        val ref = userDoc(uid).collection("orders").document()
        val orderNum = order.orderNumber.ifBlank { "THZ-${System.currentTimeMillis() % 100000}" }
        val payload = mapOf(
            "userId" to uid,
            "orderNumber" to orderNum.take(64),
            "customerId" to order.customerId.take(128),
            "customerName" to order.customerName.trim().take(120),
            "phone" to order.phone.trim().take(40),
            "address" to order.address.trim().take(500),
            "productId" to order.productId.take(128),
            "productName" to order.productName.trim().take(160),
            "quantity" to order.quantity.coerceAtLeast(1L),
            "unitPrice" to order.unitPrice.coerceAtLeast(0.0),
            "discount" to order.discount.coerceAtLeast(0.0),
            "deliveryCharge" to order.deliveryCharge.coerceAtLeast(0.0),
            "totalAmount" to order.totalAmount.coerceAtLeast(0.0),
            "paymentMethod" to order.paymentMethod.take(60),
            "paymentStatus" to order.paymentStatus.take(40),
            "status" to order.status,
            "notes" to order.notes.take(1000),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        ref.set(payload).await()
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/orders")
        Result.failure(e)
    }

    suspend fun updateOrderStatus(order: Order, newStatus: OrderStatus, matchedProduct: Product?): Result<Unit> = try {
        val uid = requireUserId()
        val oldStatus = order.orderStatusEnum
        userDoc(uid).collection("orders").document(order.id).update(
            mapOf(
                "status" to newStatus.name,
                "paymentStatus" to if (newStatus == OrderStatus.DELIVERED) "Paid" else order.paymentStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (matchedProduct != null) {
            when {
                oldStatus in listOf(OrderStatus.NEW_ORDER, OrderStatus.AWAITING_CONFIRMATION) &&
                    newStatus == OrderStatus.CONFIRMED -> {
                    val qtyToReserve = order.quantity.coerceAtMost(matchedProduct.availableQty)
                    val newAvail = (matchedProduct.availableQty - qtyToReserve).coerceAtLeast(0L)
                    val newRes = matchedProduct.reservedQty + qtyToReserve
                    val prodStatus = if (newAvail <= 0L) ProductStatus.OUT_OF_STOCK.name else if (newAvail < 5L) ProductStatus.LOW_STOCK.name else ProductStatus.IN_STOCK.name
                    userDoc(uid).collection("products").document(matchedProduct.id).update(
                        mapOf(
                            "availableQty" to newAvail,
                            "reservedQty" to newRes,
                            "status" to prodStatus,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    logStockMovement(uid, matchedProduct.id, matchedProduct.name, -qtyToReserve, "Reserved for order ${order.orderNumber}", matchedProduct.availableQty, newAvail)
                }
                newStatus == OrderStatus.DELIVERED && oldStatus != OrderStatus.DELIVERED -> {
                    val releaseRes = order.quantity.coerceAtMost(matchedProduct.reservedQty)
                    val newRes = (matchedProduct.reservedQty - releaseRes).coerceAtLeast(0L)
                    val newSold = matchedProduct.soldQty + order.quantity
                    userDoc(uid).collection("products").document(matchedProduct.id).update(
                        mapOf(
                            "reservedQty" to newRes,
                            "soldQty" to newSold,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                newStatus in listOf(OrderStatus.CANCELLED, OrderStatus.RETURNED) &&
                    oldStatus in listOf(OrderStatus.CONFIRMED, OrderStatus.PROCESSING, OrderStatus.READY_TO_SHIP, OrderStatus.SHIPPED) -> {
                    val restoreQty = order.quantity
                    val newAvail = matchedProduct.availableQty + restoreQty
                    val newRes = (matchedProduct.reservedQty - restoreQty).coerceAtLeast(0L)
                    val prodStatus = if (newAvail < 5L) ProductStatus.LOW_STOCK.name else ProductStatus.IN_STOCK.name
                    userDoc(uid).collection("products").document(matchedProduct.id).update(
                        mapOf(
                            "availableQty" to newAvail,
                            "reservedQty" to newRes,
                            "status" to prodStatus,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    logStockMovement(uid, matchedProduct.id, matchedProduct.name, restoreQty, "Restored from ${newStatus.label} ${order.orderNumber}", matchedProduct.availableQty, newAvail)
                }
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/orders/${order.id}")
        Result.failure(e)
    }

    suspend fun saveCustomer(customer: Customer): Result<String> = try {
        val uid = requireUserId()
        require(customer.name.isNotBlank()) { "Customer name is required." }
        val col = userDoc(uid).collection("customers")
        val ref = if (customer.id.isBlank()) col.document() else col.document(customer.id)
        if (customer.id.isBlank()) {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to customer.name.trim().take(120),
                    "phone" to customer.phone.trim().take(40),
                    "messengerId" to customer.messengerId.take(128),
                    "address" to customer.address.take(500),
                    "totalOrders" to customer.totalOrders.coerceAtLeast(0L),
                    "totalSpent" to customer.totalSpent.coerceAtLeast(0.0),
                    "preferredCategory" to customer.preferredCategory.take(80),
                    "notes" to customer.notes.take(1000),
                    "status" to customer.status,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.update(
                mapOf(
                    "name" to customer.name.trim().take(120),
                    "phone" to customer.phone.trim().take(40),
                    "messengerId" to customer.messengerId.take(128),
                    "address" to customer.address.take(500),
                    "totalOrders" to customer.totalOrders.coerceAtLeast(0L),
                    "totalSpent" to customer.totalSpent.coerceAtLeast(0.0),
                    "preferredCategory" to customer.preferredCategory.take(80),
                    "notes" to customer.notes.take(1000),
                    "status" to customer.status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/customers")
        Result.failure(e)
    }

    suspend fun addConversationWithMessage(
        customerName: String,
        initialMessage: String,
        intent: String = "INQUIRY",
        matchedProductId: String = ""
    ): Result<String> = try {
        val uid = requireUserId()
        val convRef = userDoc(uid).collection("conversations").document()
        convRef.set(
            mapOf(
                "userId" to uid,
                "customerName" to customerName.trim().take(120),
                "customerId" to "",
                "platform" to "Messenger",
                "lastMessage" to initialMessage.take(1000),
                "unreadCount" to 1L,
                "humanTakeover" to false,
                "escalated" to false,
                "resolved" to false,
                "intent" to intent.take(80),
                "matchedProductId" to matchedProductId.take(128),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        convRef.collection("messages").document().set(
            mapOf(
                "userId" to uid,
                "sender" to "CUSTOMER",
                "text" to initialMessage.take(4000),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(convRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/conversations")
        Result.failure(e)
    }

    suspend fun appendMessage(
        conversationId: String,
        sender: String,
        text: String,
        matchedProductId: String? = null
    ): Result<Unit> = try {
        val uid = requireUserId()
        val convRef = userDoc(uid).collection("conversations").document(conversationId)
        val msgPayload = mapOf(
            "userId" to uid,
            "sender" to sender,
            "text" to text.take(4000),
            "matchedProductId" to matchedProductId?.take(128),
            "createdAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
        convRef.collection("messages").document().set(msgPayload).await()
        convRef.update(
            mapOf(
                "lastMessage" to text.take(1000),
                "unreadCount" to if (sender == "CUSTOMER") 1L else 0L,
                "matchedProductId" to (matchedProductId ?: ""),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/conversations/$conversationId/messages")
        Result.failure(e)
    }

    suspend fun updateConversationFlags(
        conversationId: String,
        humanTakeover: Boolean? = null,
        escalated: Boolean? = null,
        resolved: Boolean? = null
    ): Result<Unit> = try {
        val uid = requireUserId()
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        humanTakeover?.let { updates["humanTakeover"] = it }
        escalated?.let { updates["escalated"] = it }
        resolved?.let { updates["resolved"] = it }
        userDoc(uid).collection("conversations").document(conversationId).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/conversations/$conversationId")
        Result.failure(e)
    }

    suspend fun updateAgent(agentId: String, updates: Map<String, Any>): Result<Unit> = try {
        val uid = requireUserId()
        val payload = updates.toMutableMap().apply { put("updatedAt", FieldValue.serverTimestamp()) }
        userDoc(uid).collection("agents").document(agentId).update(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/agents/$agentId")
        Result.failure(e)
    }

    suspend fun recordAgentLog(
        agentId: String,
        agentName: String,
        department: String,
        command: String,
        summary: String,
        status: String = "COMPLETED",
        providerUsed: String = "gemini-4-hydrogen",
        durationMs: Long = 0L
    ): Result<Unit> = try {
        val uid = requireUserId()
        userDoc(uid).collection("agentLogs").document().set(
            mapOf(
                "userId" to uid,
                "agentId" to agentId.take(128),
                "agentName" to agentName.take(100),
                "department" to department.take(80),
                "command" to command.take(1000),
                "summary" to summary.take(4000),
                "status" to status,
                "providerUsed" to providerUsed.take(80),
                "durationMs" to durationMs.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/agentLogs")
        Result.failure(e)
    }

    suspend fun createApprovalRequest(
        title: String,
        actionType: String,
        responsibleAgent: String,
        reason: String,
        previewText: String,
        riskLevel: RiskLevel,
        targetId: String = ""
    ): Result<String> = try {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("approvals").document()
        ref.set(
            mapOf(
                "userId" to uid,
                "title" to title.take(160),
                "actionType" to actionType.take(80),
                "responsibleAgent" to responsibleAgent.take(100),
                "reason" to reason.take(1000),
                "previewText" to previewText.take(4000),
                "riskLevel" to riskLevel.name,
                "status" to ApprovalStatus.PENDING.name,
                "targetId" to targetId.take(128),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/approvals")
        Result.failure(e)
    }

    suspend fun decideApproval(approvalId: String, newStatus: ApprovalStatus, editedPreview: String? = null): Result<Unit> = try {
        val uid = requireUserId()
        val updates = mutableMapOf<String, Any>(
            "status" to newStatus.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!editedPreview.isNullOrBlank()) {
            updates["previewText"] = editedPreview.take(4000)
        }
        userDoc(uid).collection("approvals").document(approvalId).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/approvals/$approvalId")
        Result.failure(e)
    }

    suspend fun saveCampaign(campaign: MarketingCampaign): Result<String> = try {
        val uid = requireUserId()
        val col = userDoc(uid).collection("campaigns")
        val ref = if (campaign.id.isBlank()) col.document() else col.document(campaign.id)
        if (campaign.id.isBlank()) {
            val payload = mapOf(
                "userId" to uid,
                "productId" to campaign.productId.take(128),
                "productName" to campaign.productName.take(160),
                "title" to campaign.title.ifBlank { "THIZ Campaign" }.take(160),
                "campaignType" to campaign.campaignType.take(80),
                "caption" to campaign.caption.take(4000),
                "promptUsed" to campaign.promptUsed.take(2000),
                "status" to campaign.status,
                "scheduledFor" to campaign.scheduledFor.take(80),
                "localImagePath" to campaign.localImagePath?.take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
        } else {
            val payload = mapOf(
                "title" to campaign.title.take(160),
                "campaignType" to campaign.campaignType.take(80),
                "caption" to campaign.caption.take(4000),
                "promptUsed" to campaign.promptUsed.take(2000),
                "status" to campaign.status,
                "scheduledFor" to campaign.scheduledFor.take(80),
                "localImagePath" to campaign.localImagePath?.take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            ref.update(payload).await()
        }
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/campaigns")
        Result.failure(e)
    }

    suspend fun saveAutomation(workflow: AutomationWorkflow): Result<String> = try {
        val uid = requireUserId()
        val col = userDoc(uid).collection("automations")
        val ref = if (workflow.id.isBlank()) col.document() else col.document(workflow.id)
        if (workflow.id.isBlank()) {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to workflow.title.take(160),
                    "triggerRule" to workflow.triggerRule.take(500),
                    "scheduleLabel" to workflow.scheduleLabel.take(80),
                    "active" to workflow.active,
                    "lastRunStatus" to workflow.lastRunStatus.take(200),
                    "runCount" to workflow.runCount.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.update(
                mapOf(
                    "title" to workflow.title.take(160),
                    "triggerRule" to workflow.triggerRule.take(500),
                    "scheduleLabel" to workflow.scheduleLabel.take(80),
                    "active" to workflow.active,
                    "lastRunStatus" to workflow.lastRunStatus.take(200),
                    "runCount" to workflow.runCount.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/automations")
        Result.failure(e)
    }

    suspend fun saveKnowledgeEntry(entry: KnowledgeEntry): Result<String> = try {
        val uid = requireUserId()
        val col = userDoc(uid).collection("knowledge")
        val ref = if (entry.id.isBlank()) col.document() else col.document(entry.id)
        if (entry.id.isBlank()) {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to entry.title.take(160),
                    "category" to entry.category.take(80),
                    "content" to entry.content.take(8000),
                    "source" to entry.source.take(160),
                    "instructionType" to entry.instructionType,
                    "version" to entry.version.coerceAtLeast(1L),
                    "targetAgentId" to entry.targetAgentId.take(128),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.update(
                mapOf(
                    "title" to entry.title.take(160),
                    "category" to entry.category.take(80),
                    "content" to entry.content.take(8000),
                    "instructionType" to entry.instructionType,
                    "version" to (entry.version + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/knowledge")
        Result.failure(e)
    }

    suspend fun deleteKnowledgeEntry(entryId: String): Result<Unit> = try {
        val uid = requireUserId()
        userDoc(uid).collection("knowledge").document(entryId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}/knowledge/$entryId")
        Result.failure(e)
    }

    suspend fun saveReport(report: BusinessReport): Result<String> = try {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("reports").document()
        ref.set(
            mapOf(
                "userId" to uid,
                "reportType" to report.reportType,
                "title" to report.title.take(200),
                "summary" to report.summary.take(8000),
                "verifiedFacts" to report.verifiedFacts.take(8000),
                "aiPredictions" to report.aiPredictions.take(8000),
                "priorities" to report.priorities.take(4000),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/reports")
        Result.failure(e)
    }

    /**
     * Explicit Demo Mode loader — ONLY runs when user clicks "Load Demo Mode" in UI.
     */
    suspend fun loadLabeledDemoMode(): Result<Unit> = try {
        val uid = requireUserId()
        val p1 = saveProduct(
            Product(
                sku = "THZ-WCH-01",
                barcode = "8801001",
                name = "[DEMO] THIZ Obsidian Smart Watch",
                category = "Electronics",
                description = "AMOLED fitness & call watch with 7-day battery, waterproof IP68.",
                sellingPrice = 2450.0,
                costPrice = 1550.0,
                discountPrice = 2150.0,
                availableQty = 18L,
                soldQty = 14L,
                reservedQty = 2L,
                keywords = "watch,smartwatch,ghori,ঘড়ি",
                deliveryInfo = "Inside Dhaka 70 BDT, Outside Dhaka 130 BDT"
            )
        ).getOrThrow()

        val p2 = saveProduct(
            Product(
                sku = "THZ-BAG-02",
                barcode = "8801002",
                name = "[DEMO] THIZ Heritage Leather Crossbody",
                category = "Fashion",
                description = "Full-grain matte black leather crossbody bag with RFID pocket.",
                sellingPrice = 1650.0,
                costPrice = 980.0,
                discountPrice = 0.0,
                availableQty = 4L,
                soldQty = 9L,
                reservedQty = 0L,
                keywords = "bag,leather,shoulder,ব্যাগ",
                deliveryInfo = "Inside Dhaka 70 BDT, Outside Dhaka 130 BDT"
            )
        ).getOrThrow()

        val custId = saveCustomer(
            Customer(
                name = "[DEMO] Tanvir Hasan",
                phone = "01711-000111",
                messengerId = "psid_demo_001",
                address = "Dhanmondi 27, Dhaka",
                totalOrders = 2L,
                totalSpent = 4100.0,
                preferredCategory = "Electronics",
                notes = "Prefers evening delivery",
                status = CustomerStatus.RETURNING.name
            )
        ).getOrThrow()

        createOrder(
            Order(
                orderNumber = "DEMO-1042",
                customerId = custId,
                customerName = "[DEMO] Tanvir Hasan",
                phone = "01711-000111",
                address = "Dhanmondi 27, Dhaka",
                productId = p1,
                productName = "[DEMO] THIZ Obsidian Smart Watch",
                quantity = 1L,
                unitPrice = 2150.0,
                discount = 300.0,
                deliveryCharge = 70.0,
                totalAmount = 2220.0,
                status = OrderStatus.CONFIRMED.name,
                notes = "Demo order"
            )
        )

        addConversationWithMessage(
            customerName = "[DEMO] Nusrat Jahan",
            initialMessage = "Ei smart watch tar dam koto? Dhaka te delivery charge koto?",
            intent = "PRICE_AND_DELIVERY",
            matchedProductId = p1
        )

        saveAutomation(
            AutomationWorkflow(
                title = "[DEMO] Morning Trend Briefing",
                triggerRule = "Every morning, find three marketing ideas for THIZ.",
                scheduleLabel = "Daily 09:00 AM",
                active = true,
                lastRunStatus = "Ready"
            )
        )
        saveAutomation(
            AutomationWorkflow(
                title = "[DEMO] Low Stock Alert (<5 units)",
                triggerRule = "Notify owner when any product has less than five units.",
                scheduleLabel = "Event-triggered",
                active = true,
                lastRunStatus = "Monitoring ${p2}"
            )
        )

        createApprovalRequest(
            title = "[DEMO] Approve 15% Eid Flash Discount",
            actionType = "DISCOUNT_APPROVAL",
            responsibleAgent = "Marketing Strategy Agent",
            reason = "Boost weekend conversion on THZ-WCH-01",
            previewText = "Apply 15% discount on [DEMO] THIZ Obsidian Smart Watch for 48 hours.",
            riskLevel = RiskLevel.MEDIUM,
            targetId = p1
        )

        Log.d("ThizRepository", "Demo mode seeded cleanly for $uid")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
