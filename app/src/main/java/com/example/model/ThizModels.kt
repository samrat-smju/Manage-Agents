package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class FacebookConnectionStatus(val label: String) {
    CONNECTED("Connected"),
    DISCONNECTED("Disconnected"),
    TOKEN_EXPIRED("Token Expired"),
    PERMISSION_REQUIRED("Permission Required"),
    RECONNECTING("Reconnecting");

    companion object {
        fun safeParse(raw: String?): FacebookConnectionStatus =
            entries.firstOrNull { it.name == raw } ?: DISCONNECTED
    }
}

enum class ProductStatus(val label: String) {
    IN_STOCK("In Stock"),
    LOW_STOCK("Low Stock"),
    OUT_OF_STOCK("Out of Stock"),
    SOLD_OUT("Sold Out"),
    RESERVED("Reserved"),
    DISCONTINUED("Discontinued");

    companion object {
        fun safeParse(raw: String?): ProductStatus =
            entries.firstOrNull { it.name == raw } ?: IN_STOCK
    }
}

enum class OrderStatus(val label: String) {
    NEW_ORDER("New Order"),
    AWAITING_CONFIRMATION("Awaiting Confirmation"),
    CONFIRMED("Confirmed"),
    PROCESSING("Processing"),
    READY_TO_SHIP("Ready to Ship"),
    SHIPPED("Shipped"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled"),
    RETURNED("Returned");

    companion object {
        fun safeParse(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: NEW_ORDER
    }
}

enum class AgentStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    STOPPED("Stopped"),
    WORKING("Working");

    companion object {
        fun safeParse(raw: String?): AgentStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class ApprovalStatus { PENDING, APPROVED, REJECTED }
enum class RiskLevel { LOW, MEDIUM, HIGH }
enum class CampaignStatus { DRAFT, PENDING_APPROVAL, APPROVED, SCHEDULED, PUBLISHED, REJECTED }
enum class InstructionType { PERMANENT, ONE_TIME, FACT, POLICY }
enum class ReportType { DAILY_CEO, TREND_RESEARCH, FORECAST }
enum class CustomerStatus { NEW, RETURNING, VIP, FLAGGED }

@Keep
@IgnoreExtraProperties
data class BusinessConfig(
    @DocumentId val id: String = "main",
    val userId: String = "",
    val businessName: String = "THIZ",
    val facebookPageName: String = "THIZ",
    val facebookPageId: String = "",
    val facebookStatus: String = FacebookConnectionStatus.DISCONNECTED.name,
    val dhakaDeliveryCharge: Double = 70.0,
    val outsideDhakaDeliveryCharge: Double = 130.0,
    val emergencyStop: Boolean = false,
    val autoReplyEnabled: Boolean = true,
    val darkMode: Boolean = true,
    val activeProvider: String = "Google Gemini (Firebase AI Logic)",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sku: String = "",
    val barcode: String = "",
    val name: String = "",
    val category: String = "",
    val description: String = "",
    val sellingPrice: Double = 0.0,
    val costPrice: Double = 0.0,
    val discountPrice: Double = 0.0,
    val availableQty: Long = 0L,
    val soldQty: Long = 0L,
    val reservedQty: Long = 0L,
    val status: String = ProductStatus.IN_STOCK.name,
    val keywords: String = "",
    val deliveryInfo: String = "Inside Dhaka 70 BDT, Outside Dhaka 130 BDT",
    val imageUri: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectivePrice: Double
        get() = if (discountPrice > 0.0 && discountPrice < sellingPrice) discountPrice else sellingPrice

    val stockStatusEnum: ProductStatus
        get() = ProductStatus.safeParse(status)
}

@Keep
@IgnoreExtraProperties
data class StockMovement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "",
    val delta: Long = 0L,
    val reason: String = "",
    val previousQty: Long = 0L,
    val newQty: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val phone: String = "",
    val address: String = "",
    val productId: String = "",
    val productName: String = "",
    val quantity: Long = 1L,
    val unitPrice: Double = 0.0,
    val discount: Double = 0.0,
    val deliveryCharge: Double = 70.0,
    val totalAmount: Double = 0.0,
    val paymentMethod: String = "Cash on Delivery",
    val paymentStatus: String = "Pending",
    val status: String = OrderStatus.NEW_ORDER.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val orderStatusEnum: OrderStatus
        get() = OrderStatus.safeParse(status)
}

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val messengerId: String = "",
    val address: String = "",
    val totalOrders: Long = 0L,
    val totalSpent: Double = 0.0,
    val preferredCategory: String = "",
    val notes: String = "",
    val status: String = CustomerStatus.NEW.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerId: String = "",
    val platform: String = "Messenger",
    val lastMessage: String = "",
    val unreadCount: Long = 0L,
    val humanTakeover: Boolean = false,
    val escalated: Boolean = false,
    val resolved: Boolean = false,
    val intent: String = "INQUIRY",
    val matchedProductId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConversationMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "CUSTOMER",
    val text: String = "",
    val matchedProductId: String? = null,
    val suggestedReply: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiAgentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val level: Long = 3L,
    val department: String = "",
    val role: String = "",
    val status: String = AgentStatus.ACTIVE.name,
    val currentTask: String = "Standby",
    val completedCount: Long = 0L,
    val failedCount: Long = 0L,
    val assignedProvider: String = "gemini-4-hydrogen",
    val instructions: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AgentLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val agentId: String = "",
    val agentName: String = "",
    val department: String = "",
    val command: String = "",
    val summary: String = "",
    val status: String = "COMPLETED",
    val providerUsed: String = "gemini-4-hydrogen",
    val durationMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ApprovalItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val actionType: String = "",
    val responsibleAgent: String = "",
    val reason: String = "",
    val previewText: String = "",
    val riskLevel: String = RiskLevel.MEDIUM.name,
    val status: String = ApprovalStatus.PENDING.name,
    val targetId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketingCampaign(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "",
    val title: String = "",
    val campaignType: String = "Promotional",
    val caption: String = "",
    val promptUsed: String = "",
    val status: String = CampaignStatus.DRAFT.name,
    val scheduledFor: String = "Unscheduled",
    val localImagePath: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AutomationWorkflow(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val triggerRule: String = "",
    val scheduleLabel: String = "",
    val active: Boolean = true,
    val lastRunStatus: String = "Ready",
    val runCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class KnowledgeEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "Policy",
    val content: String = "",
    val source: String = "Owner Instruction",
    val instructionType: String = InstructionType.PERMANENT.name,
    val version: Long = 1L,
    val targetAgentId: String = "ALL",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BusinessReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reportType: String = ReportType.DAILY_CEO.name,
    val title: String = "",
    val summary: String = "",
    val verifiedFacts: String = "",
    val aiPredictions: String = "",
    val priorities: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
