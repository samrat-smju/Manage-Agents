package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.model.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface StreamState<out T> {
    data object Loading : StreamState<Nothing>
    data class Success<T>(val data: T) : StreamState<T>
    data class Error(val message: String) : StreamState<Nothing>
}

sealed interface OpUiState {
    data object Idle : OpUiState
    data class Working(val label: String) : OpUiState
    data class Success(val message: String) : OpUiState
    data class Error(val message: String) : OpUiState
}

enum class ThizSection(val route: String, val title: String, val shortTitle: String) {
    DASHBOARD("dashboard", "Dashboard", "Home"),
    CEO_COMMAND("ceo_command", "CEO Command Center", "CEO"),
    AI_WORKFORCE("ai_workforce", "AI Workforce", "Agents"),
    MARKETING_STUDIO("marketing_studio", "Marketing Studio", "Studio"),
    FACEBOOK_MANAGER("facebook_manager", "Facebook Manager", "Facebook"),
    CUSTOMER_INBOX("customer_inbox", "Customer Inbox", "Inbox"),
    PRODUCTS_INVENTORY("products_inventory", "Products & Inventory", "Products"),
    ORDERS("orders", "Orders", "Orders"),
    CUSTOMERS_CRM("customers_crm", "Customers / CRM", "CRM"),
    RESEARCH_TRENDS("research_trends", "Research & Trends", "Research"),
    ANALYTICS_REPORTS("analytics_reports", "Analytics & Reports", "Analytics"),
    AI_PROVIDERS("ai_providers", "AI Provider Connections", "Providers"),
    APPROVALS("approvals", "Approvals & Notifications", "Approvals"),
    AUTOMATION("automation", "Automation & Schedule", "Automation"),
    TRAINING_KNOWLEDGE("training_knowledge", "Training & Knowledge", "Knowledge"),
    SETTINGS_SECURITY("settings_security", "Settings & Security", "Settings")
}

data class MarketingStudioState(
    val selectedProductId: String = "",
    val referenceBitmap: Bitmap? = null,
    val generatedBitmap: Bitmap? = null,
    val previousBitmap: Bitmap? = null,
    val generatedCaption: String = "",
    val campaignType: String = "Promotional",
    val feedbackPrompt: String = "",
    val generatingImage: Boolean = false,
    val generatingCaption: Boolean = false,
    val error: String? = null
)

class ThizViewModel(
    private val repo: ThizRepository,
    private val aiEngine: ThizAiEngine,
    private val fbRepo: FacebookGraphRepository,
    val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<List<T>>.toStreamState(tag: String): StateFlow<StreamState<List<T>>> =
        map<List<T>, StreamState<List<T>>> { StreamState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w("ThizVM", "Error observing $tag", root)
                emit(StreamState.Error(root.message ?: "Failed to load $tag"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreamState.Loading)

    val businessConfig: StateFlow<BusinessConfig> = repo.observeBusinessConfig(currentUserId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.w("ThizVM", "Config stream error", fsErr ?: error)
            emit(BusinessConfig(userId = currentUserId))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), BusinessConfig(userId = currentUserId))

    val productsState = repo.observeProducts(currentUserId).toStreamState("products")
    val stockMovementsState = repo.observeStockMovements(currentUserId).toStreamState("stockMovements")
    val ordersState = repo.observeOrders(currentUserId).toStreamState("orders")
    val customersState = repo.observeCustomers(currentUserId).toStreamState("customers")
    val conversationsState = repo.observeConversations(currentUserId).toStreamState("conversations")
    val agentsState = repo.observeAgents(currentUserId).toStreamState("agents")
    val agentLogsState = repo.observeAgentLogs(currentUserId).toStreamState("agentLogs")
    val approvalsState = repo.observeApprovals(currentUserId).toStreamState("approvals")
    val campaignsState = repo.observeCampaigns(currentUserId).toStreamState("campaigns")
    val automationsState = repo.observeAutomations(currentUserId).toStreamState("automations")
    val knowledgeState = repo.observeKnowledge(currentUserId).toStreamState("knowledge")
    val reportsState = repo.observeReports(currentUserId).toStreamState("reports")

    private val _selectedConversationId = MutableStateFlow<String?>(null)
    val selectedConversationId: StateFlow<String?> = _selectedConversationId.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeMessages: StateFlow<List<ConversationMessage>> = _selectedConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else repo.observeMessages(currentUserId, convId).catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
                ) throw error
                emit(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _opState = MutableStateFlow<OpUiState>(OpUiState.Idle)
    val opState: StateFlow<OpUiState> = _opState.asStateFlow()

    private val _lastCeoPlan = MutableStateFlow<CeoCommandPlan?>(null)
    val lastCeoPlan: StateFlow<CeoCommandPlan?> = _lastCeoPlan.asStateFlow()

    private val _marketingState = MutableStateFlow(MarketingStudioState())
    val marketingState: StateFlow<MarketingStudioState> = _marketingState.asStateFlow()

    private val _inboxSuggestion = MutableStateFlow<InboxAiSuggestion?>(null)
    val inboxSuggestion: StateFlow<InboxAiSuggestion?> = _inboxSuggestion.asStateFlow()

    private val _lastTrendResearch = MutableStateFlow<TrendResearchOutput?>(null)
    val lastTrendResearch: StateFlow<TrendResearchOutput?> = _lastTrendResearch.asStateFlow()

    private val _facebookPageInfo = MutableStateFlow<FacebookPageInfo?>(null)
    val facebookPageInfo: StateFlow<FacebookPageInfo?> = _facebookPageInfo.asStateFlow()

    private val _agentChatReply = MutableStateFlow<Pair<String, String>?>(null)
    val agentChatReply: StateFlow<Pair<String, String>?> = _agentChatReply.asStateFlow()

    init {
        viewModelScope.launch {
            repo.ensureWorkspaceBootstrapped()
            val creds = fbRepo.getDecryptedPageToken()
            if (creds != null) {
                fbRepo.verifyAndFetchPageInfo(creds.first, creds.second).onSuccess { info ->
                    _facebookPageInfo.value = info
                }
            }
        }
    }

    fun clearOpState() {
        _opState.value = OpUiState.Idle
    }

    fun selectConversation(conversationId: String?) {
        _selectedConversationId.value = conversationId
        _inboxSuggestion.value = null
    }

    fun toggleEmergencyStop() {
        val current = businessConfig.value.emergencyStop
        viewModelScope.launch {
            repo.updateBusinessConfig(mapOf("emergencyStop" to !current))
            if (!current) {
                _opState.value = OpUiState.Success("EMERGENCY STOP activated: All automated AI actions paused.")
            } else {
                _opState.value = OpUiState.Success("Automation resumed.")
            }
        }
    }

    fun toggleDarkMode() {
        val current = businessConfig.value.darkMode
        viewModelScope.launch {
            repo.updateBusinessConfig(mapOf("darkMode" to !current))
        }
    }

    fun updateDeliveryCharges(dhaka: Double, outside: Double, autoReply: Boolean) {
        viewModelScope.launch {
            repo.updateBusinessConfig(
                mapOf(
                    "dhakaDeliveryCharge" to dhaka.coerceAtLeast(0.0),
                    "outsideDhakaDeliveryCharge" to outside.coerceAtLeast(0.0),
                    "autoReplyEnabled" to autoReply
                )
            ).onSuccess {
                _opState.value = OpUiState.Success("Business settings saved.")
            }.onFailure {
                _opState.value = OpUiState.Error(it.message ?: "Failed to update settings.")
            }
        }
    }

    fun loadDemoMode() {
        viewModelScope.launch {
            _opState.value = OpUiState.Working("Loading labeled [DEMO] THIZ dataset...")
            repo.loadLabeledDemoMode()
                .onSuccess { _opState.value = OpUiState.Success("Demo mode data loaded cleanly.") }
                .onFailure { _opState.value = OpUiState.Error(it.message ?: "Failed to load demo data.") }
        }
    }

    // --- CEO Command Center ---
    fun runCeoCommand(command: String) {
        if (command.isBlank()) return
        if (businessConfig.value.emergencyStop) {
            _opState.value = OpUiState.Error("Emergency STOP is active. Resume operations in the top bar before running AI commands.")
            return
        }
        viewModelScope.launch {
            val start = System.currentTimeMillis()
            _opState.value = OpUiState.Working("CEO Agent orchestrating THIZ workforce...")
            try {
                val prods = (productsState.value as? StreamState.Success)?.data.orEmpty()
                val orders = (ordersState.value as? StreamState.Success)?.data.orEmpty()
                val kb = (knowledgeState.value as? StreamState.Success)?.data.orEmpty()
                val cfg = businessConfig.value

                val plan = aiEngine.orchestrateCeoCommand(
                    command = command,
                    products = prods,
                    orders = orders,
                    knowledge = kb,
                    dhakaDelivery = cfg.dhakaDeliveryCharge,
                    outsideDelivery = cfg.outsideDhakaDeliveryCharge
                )
                _lastCeoPlan.value = plan
                val duration = System.currentTimeMillis() - start

                repo.recordAgentLog(
                    agentId = "ceo_orchestrator",
                    agentName = "CEO Agent (THIZ Orchestrator)",
                    department = plan.department,
                    command = command,
                    summary = plan.executionSummary,
                    status = if (plan.requiresApproval) "PENDING_APPROVAL" else "COMPLETED",
                    providerUsed = plan.providerUsed,
                    durationMs = duration
                )

                if (plan.requiresApproval && plan.approvalTitle.isNotBlank()) {
                    val risk = RiskLevel.entries.firstOrNull { it.name == plan.riskLevel } ?: RiskLevel.MEDIUM
                    repo.createApprovalRequest(
                        title = plan.approvalTitle,
                        actionType = "CEO_DELEGATED_ACTION",
                        responsibleAgent = plan.assignedAgents.firstOrNull() ?: "CEO Agent",
                        reason = "Requested via CEO Command: $command",
                        previewText = plan.approvalPreview.ifBlank { plan.executionSummary },
                        riskLevel = risk
                    )
                }
                _opState.value = OpUiState.Success("CEO Agent completed orchestration via ${plan.providerUsed}.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ThizVM", "CEO command failed", e)
                repo.recordAgentLog(
                    agentId = "ceo_orchestrator",
                    agentName = "CEO Agent (THIZ Orchestrator)",
                    department = "Executive",
                    command = command,
                    summary = e.localizedMessage ?: "Command failed",
                    status = "FAILED"
                )
                _opState.value = OpUiState.Error(e.localizedMessage ?: "CEO orchestration failed.")
            }
        }
    }

    // --- AI Workforce Controls & Agent Chat ---
    fun setAgentStatus(agent: AiAgentRecord, newStatus: AgentStatus) {
        viewModelScope.launch {
            repo.updateAgent(
                agent.id,
                mapOf(
                    "status" to newStatus.name,
                    "currentTask" to if (newStatus == AgentStatus.ACTIVE) "Ready for command" else newStatus.label
                )
            )
        }
    }

    fun updateAgentInstructions(agent: AiAgentRecord, newInstructions: String) {
        viewModelScope.launch {
            repo.updateAgent(agent.id, mapOf("instructions" to newInstructions.take(4000)))
                .onSuccess { _opState.value = OpUiState.Success("Updated ${agent.name} instructions.") }
        }
    }

    fun chatWithAgent(agent: AiAgentRecord, question: String) {
        if (question.isBlank()) return
        viewModelScope.launch {
            _opState.value = OpUiState.Working("${agent.name} thinking...")
            try {
                val reply = aiEngine.askSingleAgent(agent.name, agent.department, agent.role, agent.instructions, question)
                _agentChatReply.value = agent.id to reply
                repo.recordAgentLog(agent.id, agent.name, agent.department, question, reply, "COMPLETED", agent.assignedProvider)
                _opState.value = OpUiState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _opState.value = OpUiState.Error(e.localizedMessage ?: "Agent reply failed.")
            }
        }
    }

    // --- Training & Knowledge Base ---
    fun submitOwnerTrainingCorrection(feedback: String) {
        if (feedback.isBlank()) return
        viewModelScope.launch {
            _opState.value = OpUiState.Working("Training THIZ workforce on your correction...")
            try {
                val parsed = aiEngine.parseTrainingCorrection(feedback)
                repo.saveKnowledgeEntry(
                    KnowledgeEntry(
                        title = parsed.title,
                        category = "Owner Training",
                        content = parsed.normalizedRule,
                        source = "Owner Correction (${parsed.targetAgents.joinToString()})",
                        instructionType = parsed.instructionType,
                        version = 1L,
                        targetAgentId = parsed.targetAgents.firstOrNull() ?: "ALL"
                    )
                )
                _opState.value = OpUiState.Success(parsed.explanation)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _opState.value = OpUiState.Error(e.localizedMessage ?: "Failed to parse training correction.")
            }
        }
    }

    fun saveManualKnowledge(entry: KnowledgeEntry) {
        viewModelScope.launch {
            repo.saveKnowledgeEntry(entry)
                .onSuccess { _opState.value = OpUiState.Success("Knowledge entry saved.") }
                .onFailure { _opState.value = OpUiState.Error(it.message ?: "Save failed.") }
        }
    }

    fun deleteKnowledge(id: String) {
        viewModelScope.launch {
            repo.deleteKnowledgeEntry(id)
        }
    }

    // --- Marketing Studio ---
    fun selectMarketingProduct(productId: String) {
        _marketingState.update { it.copy(selectedProductId = productId, error = null) }
    }

    fun setMarketingCampaignType(type: String) {
        _marketingState.update { it.copy(campaignType = type) }
    }

    fun setMarketingFeedback(feedback: String) {
        _marketingState.update { it.copy(feedbackPrompt = feedback) }
    }

    fun loadMarketingProductImage(context: Context, uri: Uri) {
        viewModelScope.launch {
            val bmp = decodeUriToBitmap(context, uri)
            if (bmp != null) {
                _marketingState.update { it.copy(referenceBitmap = bmp, error = null) }
            } else {
                _marketingState.update { it.copy(error = "Could not decode selected image.") }
            }
        }
    }

    fun generateMarketingDesign(product: Product) {
        val state = _marketingState.value
        viewModelScope.launch {
            _marketingState.update { it.copy(generatingImage = true, error = null) }
            try {
                val kb = (knowledgeState.value as? StreamState.Success)?.data.orEmpty()
                val bmp = aiEngine.generateMarketingVisual(
                    product = product,
                    campaignType = state.campaignType,
                    creativeFeedback = state.feedbackPrompt,
                    referenceProductBitmap = state.referenceBitmap,
                    trainingRules = kb
                )
                _marketingState.update {
                    it.copy(
                        previousBitmap = it.generatedBitmap,
                        generatedBitmap = bmp,
                        generatingImage = false
                    )
                }
                repo.recordAgentLog(
                    "agt_img_gen", "Image Generation Agent", "Marketing",
                    "Generate ${state.campaignType} visual for ${product.name}",
                    "Generated marketing visual preserving product reference.",
                    "COMPLETED", "gemini-nano-banana-2.1"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ThizVM", "Marketing image gen failed", e)
                _marketingState.update {
                    it.copy(generatingImage = false, error = e.localizedMessage ?: "Image generation failed.")
                }
            }
        }
    }

    fun generateMarketingCaption(product: Product) {
        val state = _marketingState.value
        viewModelScope.launch {
            _marketingState.update { it.copy(generatingCaption = true, error = null) }
            try {
                val kb = (knowledgeState.value as? StreamState.Success)?.data.orEmpty()
                val caption = aiEngine.generateMarketingCaption(product, state.campaignType, state.feedbackPrompt, kb)
                _marketingState.update { it.copy(generatedCaption = caption, generatingCaption = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _marketingState.update {
                    it.copy(generatingCaption = false, error = e.localizedMessage ?: "Caption generation failed.")
                }
            }
        }
    }

    fun submitCampaignForApproval(product: Product, scheduledFor: String) {
        val state = _marketingState.value
        val caption = state.generatedCaption.ifBlank { "${product.name} — Available now at THIZ for ${product.effectivePrice} BDT!" }
        viewModelScope.launch {
            _opState.value = OpUiState.Working("Submitting campaign for owner approval...")
            val campRes = repo.saveCampaign(
                MarketingCampaign(
                    productId = product.id,
                    productName = product.name,
                    title = "${state.campaignType}: ${product.name}",
                    campaignType = state.campaignType,
                    caption = caption,
                    promptUsed = state.feedbackPrompt,
                    status = CampaignStatus.PENDING_APPROVAL.name,
                    scheduledFor = scheduledFor.ifBlank { "Immediate upon approval" }
                )
            )
            campRes.onSuccess { campId ->
                repo.createApprovalRequest(
                    title = "Publish ${state.campaignType} Post: ${product.name}",
                    actionType = "PUBLISH_POST",
                    responsibleAgent = "Facebook Publisher",
                    reason = "Newly generated THIZ marketing campaign requires owner approval before publishing.",
                    previewText = caption,
                    riskLevel = RiskLevel.MEDIUM,
                    targetId = campId
                )
                _opState.value = OpUiState.Success("Campaign queued in Approvals & Notifications.")
            }.onFailure {
                _opState.value = OpUiState.Error(it.message ?: "Failed to save campaign.")
            }
        }
    }

    // --- Approvals ---
    fun approveItem(item: ApprovalItem, editedPreview: String? = null) {
        viewModelScope.launch {
            val finalText = editedPreview?.takeIf { it.isNotBlank() } ?: item.previewText
            repo.decideApproval(item.id, ApprovalStatus.APPROVED, finalText)
                .onSuccess {
                    if (item.actionType == "PUBLISH_POST" && fbRepo.hasStoredToken()) {
                        fbRepo.publishPagePost(finalText)
                            .onSuccess { postId ->
                                _opState.value = OpUiState.Success("Approved and published to THIZ Facebook Page (ID: $postId).")
                            }
                            .onFailure { err ->
                                _opState.value = OpUiState.Error("Approved, but Facebook publish returned: ${err.message}")
                            }
                    } else {
                        _opState.value = OpUiState.Success("Approved: ${item.title}")
                    }
                }
                .onFailure { _opState.value = OpUiState.Error(it.message ?: "Approval update failed.") }
        }
    }

    fun rejectItem(item: ApprovalItem) {
        viewModelScope.launch {
            repo.decideApproval(item.id, ApprovalStatus.REJECTED)
                .onSuccess { _opState.value = OpUiState.Success("Rejected: ${item.title}") }
        }
    }

    // --- Facebook Manager ---
    fun connectFacebookPage(pageId: String, accessToken: String) {
        if (pageId.isBlank() || accessToken.isBlank()) {
            _opState.value = OpUiState.Error("Enter both Facebook Page ID and Page Access Token.")
            return
        }
        viewModelScope.launch {
            _opState.value = OpUiState.Working("Verifying official Meta Graph API connection...")
            repo.updateBusinessConfig(mapOf("facebookStatus" to FacebookConnectionStatus.RECONNECTING.name))
            fbRepo.verifyAndFetchPageInfo(pageId, accessToken)
                .onSuccess { info ->
                    fbRepo.saveEncryptedPageToken(info.pageId, accessToken)
                    _facebookPageInfo.value = info
                    repo.updateBusinessConfig(
                        mapOf(
                            "facebookPageId" to info.pageId,
                            "facebookPageName" to info.pageName,
                            "facebookStatus" to FacebookConnectionStatus.CONNECTED.name
                        )
                    )
                    _opState.value = OpUiState.Success("Connected to Facebook Page: ${info.pageName}")
                }
                .onFailure { err ->
                    val status = if (err.message?.contains("expired", true) == true) {
                        FacebookConnectionStatus.TOKEN_EXPIRED
                    } else if (err.message?.contains("permission", true) == true) {
                        FacebookConnectionStatus.PERMISSION_REQUIRED
                    } else {
                        FacebookConnectionStatus.DISCONNECTED
                    }
                    repo.updateBusinessConfig(mapOf("facebookStatus" to status.name))
                    _opState.value = OpUiState.Error(err.message ?: "Meta verification failed.")
                }
        }
    }

    fun disconnectFacebookPage() {
        viewModelScope.launch {
            fbRepo.clearToken()
            _facebookPageInfo.value = null
            repo.updateBusinessConfig(
                mapOf(
                    "facebookPageId" to "",
                    "facebookStatus" to FacebookConnectionStatus.DISCONNECTED.name
                )
            )
            _opState.value = OpUiState.Success("Disconnected Facebook Page token.")
        }
    }

    // --- Customer Inbox ---
    fun createIncomingCustomerMessage(customerName: String, message: String) {
        if (customerName.isBlank() || message.isBlank()) return
        viewModelScope.launch {
            repo.addConversationWithMessage(customerName, message)
                .onSuccess { id -> selectConversation(id) }
        }
    }

    fun analyzeInboxMessage(
        context: Context,
        conversation: Conversation,
        customerMessage: String,
        attachedImageUri: Uri? = null
    ) {
        if (businessConfig.value.emergencyStop) {
            _opState.value = OpUiState.Error("Emergency STOP is active.")
            return
        }
        viewModelScope.launch {
            _opState.value = OpUiState.Working("Customer Service Agent analyzing message...")
            try {
                val bmp = attachedImageUri?.let { decodeUriToBitmap(context, it) }
                val prods = (productsState.value as? StreamState.Success)?.data.orEmpty()
                val kb = (knowledgeState.value as? StreamState.Success)?.data.orEmpty()
                val cfg = businessConfig.value

                val suggestion = aiEngine.generateInboxSuggestion(
                    customerMessage = customerMessage,
                    products = prods,
                    knowledge = kb,
                    dhakaDelivery = cfg.dhakaDeliveryCharge,
                    outsideDelivery = cfg.outsideDhakaDeliveryCharge,
                    customerImage = bmp
                )
                _inboxSuggestion.value = suggestion
                if (suggestion.needsEscalation) {
                    repo.updateConversationFlags(conversation.id, escalated = true)
                }
                _opState.value = OpUiState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _opState.value = OpUiState.Error(e.localizedMessage ?: "AI reply analysis failed.")
            }
        }
    }

    fun sendConversationReply(conversation: Conversation, text: String, asOwner: Boolean) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val sender = if (asOwner) "OWNER" else "AI"
            repo.appendMessage(conversation.id, sender, text, _inboxSuggestion.value?.matchedProductId)
                .onSuccess {
                    if (!asOwner && conversation.humanTakeover) {
                        _opState.value = OpUiState.Error("Human takeover is enabled; AI will not interrupt.")
                    } else {
                        _inboxSuggestion.value = null
                    }
                }
        }
    }

    fun toggleHumanTakeover(conversation: Conversation) {
        viewModelScope.launch {
            repo.updateConversationFlags(conversation.id, humanTakeover = !conversation.humanTakeover)
        }
    }

    fun markConversationResolved(conversation: Conversation) {
        viewModelScope.launch {
            repo.updateConversationFlags(conversation.id, resolved = !conversation.resolved)
        }
    }

    fun createDraftOrderFromInbox(conversation: Conversation, suggestion: InboxAiSuggestion) {
        val prods = (productsState.value as? StreamState.Success)?.data.orEmpty()
        val matched = prods.firstOrNull { it.id == suggestion.matchedProductId }
        val cfg = businessConfig.value
        val unitPrice = matched?.effectivePrice ?: 0.0
        val delivery = if (suggestion.draftAddress.contains("Dhaka", ignoreCase = true)) {
            cfg.dhakaDeliveryCharge
        } else {
            cfg.outsideDhakaDeliveryCharge
        }
        val qty = suggestion.draftQuantity.toLong().coerceAtLeast(1L)
        val total = (unitPrice * qty) + delivery

        viewModelScope.launch {
            repo.createOrder(
                Order(
                    customerName = conversation.customerName,
                    phone = suggestion.draftCustomerPhone,
                    address = suggestion.draftAddress,
                    productId = matched?.id ?: "",
                    productName = matched?.name ?: suggestion.matchedProductName.ifBlank { "Pending Product Clarification" },
                    quantity = qty,
                    unitPrice = unitPrice,
                    deliveryCharge = delivery,
                    totalAmount = total,
                    status = OrderStatus.AWAITING_CONFIRMATION.name,
                    notes = "Drafted from Messenger conversation ${conversation.id}"
                )
            ).onSuccess {
                _opState.value = OpUiState.Success("Draft order created in Orders (Awaiting Confirmation).")
            }
        }
    }

    // --- Products, Orders, Customers ---
    fun saveProduct(product: Product) {
        viewModelScope.launch {
            repo.saveProduct(product)
                .onSuccess { _opState.value = OpUiState.Success("Product saved.") }
                .onFailure { _opState.value = OpUiState.Error(it.message ?: "Failed to save product.") }
        }
    }

    fun adjustStock(product: Product, delta: Long, reason: String) {
        viewModelScope.launch {
            repo.adjustProductStock(product, delta, reason)
                .onSuccess { _opState.value = OpUiState.Success("Stock updated for ${product.name}.") }
                .onFailure { _opState.value = OpUiState.Error(it.message ?: "Stock update failed.") }
        }
    }

    fun saveOrder(order: Order) {
        viewModelScope.launch {
            repo.createOrder(order)
                .onSuccess { _opState.value = OpUiState.Success("Order created.") }
                .onFailure { _opState.value = OpUiState.Error(it.message ?: "Order creation failed.") }
        }
    }

    fun advanceOrderStatus(order: Order, newStatus: OrderStatus) {
        val prods = (productsState.value as? StreamState.Success)?.data.orEmpty()
        val matched = prods.firstOrNull { it.id == order.productId }
        viewModelScope.launch {
            repo.updateOrderStatus(order, newStatus, matched)
                .onSuccess { _opState.value = OpUiState.Success("Order ${order.orderNumber} -> ${newStatus.label}") }
                .onFailure { _opState.value = OpUiState.Error(it.message ?: "Order update failed.") }
        }
    }

    fun saveCustomer(customer: Customer) {
        viewModelScope.launch {
            repo.saveCustomer(customer)
                .onSuccess { _opState.value = OpUiState.Success("Customer saved.") }
                .onFailure { _opState.value = OpUiState.Error(it.message ?: "Failed to save customer.") }
        }
    }

    // --- Research & Daily CEO Report ---
    fun runTrendResearch(topic: String) {
        if (topic.isBlank()) return
        viewModelScope.launch {
            _opState.value = OpUiState.Working("Research & Growth Manager analyzing market...")
            try {
                val prods = (productsState.value as? StreamState.Success)?.data.orEmpty()
                val orders = (ordersState.value as? StreamState.Success)?.data.orEmpty()
                val result = aiEngine.generateTrendResearch(topic, prods, orders)
                _lastTrendResearch.value = result
                repo.saveReport(
                    BusinessReport(
                        reportType = ReportType.TREND_RESEARCH.name,
                        title = result.ideaTitle.ifBlank { "Trend Research: $topic" },
                        summary = "${result.whyTrending}\nOpportunity: ${result.marketingOpportunity}",
                        verifiedFacts = result.verifiedBasis,
                        aiPredictions = result.aiPredictionsNote,
                        priorities = result.nextAction
                    )
                )
                _opState.value = OpUiState.Success("Trend research generated & archived.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _opState.value = OpUiState.Error(e.localizedMessage ?: "Trend research failed.")
            }
        }
    }

    fun generateDailyCeoReport() {
        viewModelScope.launch {
            _opState.value = OpUiState.Working("CEO Agent compiling today's business report...")
            try {
                val prods = (productsState.value as? StreamState.Success)?.data.orEmpty()
                val orders = (ordersState.value as? StreamState.Success)?.data.orEmpty()
                val convs = (conversationsState.value as? StreamState.Success)?.data.orEmpty()
                val approvals = (approvalsState.value as? StreamState.Success)?.data.orEmpty()

                val report = aiEngine.generateDailyCeoReport(
                    products = prods,
                    orders = orders,
                    openConversations = convs.count { !it.resolved },
                    pendingApprovals = approvals.count { it.status == ApprovalStatus.PENDING.name }
                )
                repo.saveReport(
                    BusinessReport(
                        reportType = ReportType.DAILY_CEO.name,
                        title = report.title,
                        summary = report.summary,
                        verifiedFacts = report.verifiedFacts,
                        aiPredictions = report.aiPredictions,
                        priorities = report.priorities
                    )
                )
                _opState.value = OpUiState.Success("Daily CEO Business Report saved.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _opState.value = OpUiState.Error(e.localizedMessage ?: "Report generation failed.")
            }
        }
    }

    // --- Automation ---
    fun saveAutomation(title: String, triggerRule: String, scheduleLabel: String) {
        if (title.isBlank() || triggerRule.isBlank()) return
        viewModelScope.launch {
            repo.saveAutomation(
                AutomationWorkflow(
                    title = title,
                    triggerRule = triggerRule,
                    scheduleLabel = scheduleLabel.ifBlank { "Daily" },
                    active = true,
                    lastRunStatus = "Scheduled"
                )
            ).onSuccess { _opState.value = OpUiState.Success("Automation rule created.") }
        }
    }

    fun toggleAutomation(workflow: AutomationWorkflow) {
        viewModelScope.launch {
            repo.saveAutomation(workflow.copy(active = !workflow.active))
        }
    }

    fun executeAutomationNow(workflow: AutomationWorkflow) {
        if (businessConfig.value.emergencyStop) {
            _opState.value = OpUiState.Error("Emergency STOP is active.")
            return
        }
        viewModelScope.launch {
            repo.saveAutomation(workflow.copy(runCount = workflow.runCount + 1, lastRunStatus = "Executed manually"))
            runCeoCommand(workflow.triggerRule)
        }
    }

    private suspend fun decodeUriToBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, _, _ ->
                    decoder.isMutableRequired = true
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
            val maxDim = 1024
            if (raw.width <= maxDim && raw.height <= maxDim) raw
            else {
                val scale = maxDim.toFloat() / maxOf(raw.width, raw.height)
                Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt(), (raw.height * scale).toInt(), true)
            }
        } catch (_: Exception) {
            null
        }
    }
}
