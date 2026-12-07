package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.ThizViewModel
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ThizAmber
import com.example.ui.theme.ThizCyan
import com.example.ui.theme.ThizEmerald
import com.example.ui.theme.ThizRose

@Composable
fun MarketingStudioScreen(
    vm: ThizViewModel,
    products: List<Product>,
    campaigns: List<MarketingCampaign>
) {
    val context = LocalContext.current
    val studio by vm.marketingState.collectAsState()
    val selectedProduct = products.firstOrNull { it.id == studio.selectedProductId } ?: products.firstOrNull()
    var scheduleText by remember { mutableStateOf("Tomorrow 8:00 PM") }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            vm.loadMarketingProductImage(context, uri)
        }
    }

    val campaignTypes = listOf("Promotional", "Discount Announcement", "Seasonal / Eid", "Lifestyle", "New Arrival", "Limited Stock")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "THIZ Marketing Studio",
                subtitle = "Upload original product PNG/cutout, generate creatives preserving product design, revise & queue for approval"
            )
        }

        if (products.isEmpty()) {
            item {
                Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("No products in catalog", style = MaterialTheme.typography.titleMedium)
                        Text("Add a product in Products & Inventory (or load [DEMO] Mode on Dashboard) to build marketing creatives.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        } else {
            item {
                Text("1. Select Product", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(products, key = { it.id }) { prod ->
                        FilterChip(
                            selected = selectedProduct?.id == prod.id,
                            onClick = { vm.selectMarketingProduct(prod.id) },
                            label = { Text("${prod.name} (৳${prod.effectivePrice.toInt()})") }
                        )
                    }
                }
            }

            if (selectedProduct != null) {
                item {
                    Text("2. Campaign Direction", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(campaignTypes) { cType ->
                            FilterChip(
                                selected = studio.campaignType == cType,
                                onClick = { vm.setMarketingCampaignType(cType) },
                                label = { Text(cType) }
                            )
                        }
                    }
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("3. Original Product Reference (Preserved)", style = MaterialTheme.typography.titleSmall)
                                    Text("Zero-permission Android Photo Picker", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(
                                    onClick = {
                                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.testTag("marketing_pick_image_btn")
                                ) {
                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Upload PNG")
                                }
                            }

                            if (studio.referenceBitmap != null) {
                                Image(
                                    bitmap = studio.referenceBitmap!!.asImageBitmap(),
                                    contentDescription = "Original product reference",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }

                            OutlinedTextField(
                                value = studio.feedbackPrompt,
                                onValueChange = { vm.setMarketingFeedback(it) },
                                label = { Text("Creative Direction / Revision Feedback") },
                                placeholder = { Text("e.g., Bangladeshi lifestyle backdrop, make product larger, add 15% discount badge") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth().testTag("marketing_feedback_input")
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { vm.generateMarketingDesign(selectedProduct) },
                                    enabled = !studio.generatingImage,
                                    modifier = Modifier.weight(1f).testTag("marketing_generate_image_btn")
                                ) {
                                    if (studio.generatingImage) {
                                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Generating...")
                                    } else {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Generate Design")
                                    }
                                }
                                FilledTonalButton(
                                    onClick = { vm.generateMarketingCaption(selectedProduct) },
                                    enabled = !studio.generatingCaption,
                                    modifier = Modifier.weight(1f).testTag("marketing_generate_caption_btn")
                                ) {
                                    Text(if (studio.generatingCaption) "Writing..." else "Write Caption")
                                }
                            }

                            if (!studio.error.isNullOrBlank()) {
                                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.small) {
                                    Text(
                                        studio.error!!,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (studio.generatedBitmap != null || studio.previousBitmap != null) {
                    item {
                        Card(border = BorderStroke(1.dp, ThizEmerald.copy(alpha = 0.5f))) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Generated Creative Preview & Version Compare", style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    if (studio.previousBitmap != null) {
                                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("Previous", style = MaterialTheme.typography.labelSmall)
                                            Image(
                                                bitmap = studio.previousBitmap!!.asImageBitmap(),
                                                contentDescription = "Previous creative",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(10.dp))
                                            )
                                        }
                                    }
                                    if (studio.generatedBitmap != null) {
                                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("Current", style = MaterialTheme.typography.labelSmall, color = ThizEmerald)
                                            Image(
                                                bitmap = studio.generatedBitmap!!.asImageBitmap(),
                                                contentDescription = "Current generated creative",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(10.dp))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("4. Caption & Approval Submission", style = MaterialTheme.typography.titleSmall)
                            OutlinedTextField(
                                value = studio.generatedCaption,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Generated Facebook Caption (BN/EN)") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = scheduleText,
                                onValueChange = { scheduleText = it },
                                label = { Text("Proposed Schedule Slot") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { vm.submitCampaignForApproval(selectedProduct, scheduleText) },
                                modifier = Modifier.fillMaxWidth().testTag("submit_campaign_approval_btn")
                            ) {
                                Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Submit to Approvals (Never Auto-Publishes)")
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader("Campaign Library", "${campaigns.size} campaigns")
        }

        items(campaigns, key = { it.id }) { camp ->
            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(camp.title, style = MaterialTheme.typography.titleSmall)
                        StatusBadge(camp.status, if (camp.status == "PUBLISHED") ThizEmerald else ThizAmber)
                    }
                    Text("${camp.productName} • ${camp.scheduledFor}", style = MaterialTheme.typography.labelSmall, color = ThizCyan)
                    Text(camp.caption, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                }
            }
        }
    }
}

@Composable
fun FacebookManagerScreen(vm: ThizViewModel) {
    val config by vm.businessConfig.collectAsState()
    val pageInfo by vm.facebookPageInfo.collectAsState()
    var pageIdInput by remember(config.facebookPageId) { mutableStateOf(config.facebookPageId) }
    var tokenInput by remember { mutableStateOf("") }
    val fbStatus = FacebookConnectionStatus.safeParse(config.facebookStatus)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Facebook Business Manager",
                subtitle = "Official Meta Graph API v21.0 integration with Android Keystore AES-256 encrypted token storage"
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Page: ${config.facebookPageName}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (config.facebookPageId.isNotBlank()) "Page ID: ${config.facebookPageId}" else "No Page ID linked",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusBadge(
                            text = fbStatus.label,
                            color = when (fbStatus) {
                                FacebookConnectionStatus.CONNECTED -> ThizEmerald
                                FacebookConnectionStatus.RECONNECTING -> ThizCyan
                                FacebookConnectionStatus.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
                                else -> ThizAmber
                            }
                        )
                    }

                    OutlinedTextField(
                        value = pageIdInput,
                        onValueChange = { pageIdInput = it },
                        label = { Text("THIZ Facebook Page ID") },
                        placeholder = { Text("e.g., 104829104829104") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("fb_page_id_input")
                    )

                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = { Text("Meta OAuth Page Access Token") },
                        placeholder = { Text("Paste official Graph API Page token (stored encrypted)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("fb_token_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                vm.connectFacebookPage(pageIdInput, tokenInput)
                                tokenInput = ""
                            },
                            modifier = Modifier.weight(1f).testTag("fb_connect_btn")
                        ) {
                            Text("Verify & Connect")
                        }
                        OutlinedButton(
                            onClick = { vm.disconnectFacebookPage() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Disconnect")
                        }
                    }
                }
            }
        }

        item {
            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Meta App Review & Official Permissions Guide", style = MaterialTheme.typography.titleSmall, color = ThizCyan)
                    Text(
                        "• Never enter your Facebook password into any app. Generate an OAuth Page Access Token from Meta for Developers.\n" +
                            "• Required Graph API permissions: pages_show_list, pages_read_engagement, pages_manage_posts, and pages_messaging.\n" +
                            "• Live publishing & Messenger automation outside app admins require Meta App Review & Business Verification.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (pageInfo != null) {
            val info = pageInfo!!
            item {
                Card(border = BorderStroke(1.dp, ThizEmerald.copy(alpha = 0.5f))) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Live Page Telemetry: ${info.pageName}", style = MaterialTheme.typography.titleMedium, color = ThizEmerald)
                        Text("Category: ${info.category} • Followers: ${info.fanCount}", style = MaterialTheme.typography.bodySmall)
                        HorizontalDivider()
                        Text("Recent Page Posts", style = MaterialTheme.typography.labelMedium)
                        if (info.recentPosts.isEmpty()) {
                            Text("No recent posts returned.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            info.recentPosts.forEach { post ->
                                Text("• ${post.message.take(120)}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerInboxScreen(
    vm: ThizViewModel,
    conversations: List<Conversation>,
    products: List<Product>
) {
    val context = LocalContext.current
    val selectedId by vm.selectedConversationId.collectAsState()
    val messages by vm.activeMessages.collectAsState()
    val suggestion by vm.inboxSuggestion.collectAsState()
    val activeConv = conversations.firstOrNull { it.id == selectedId } ?: conversations.firstOrNull()

    LaunchedEffect(activeConv?.id) {
        if (activeConv != null && selectedId != activeConv.id) {
            vm.selectConversation(activeConv.id)
        }
    }

    var newCustomerName by remember { mutableStateOf("") }
    var newCustomerMsg by remember { mutableStateOf("") }
    var showNewThreadDialog by remember { mutableStateOf(false) }
    var ownerDraftReply by remember { mutableStateOf("") }
    var attachedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        attachedPhotoUri = uri
    }

    if (showNewThreadDialog) {
        AlertDialog(
            onDismissRequest = { showNewThreadDialog = false },
            title = { Text("Log Incoming Customer Message") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newCustomerName, onValueChange = { newCustomerName = it }, label = { Text("Customer Name") })
                    OutlinedTextField(
                        value = newCustomerMsg,
                        onValueChange = { newCustomerMsg = it },
                        label = { Text("Message (Bangla / English / Banglish)") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.createIncomingCustomerMessage(newCustomerName, newCustomerMsg)
                    newCustomerName = ""
                    newCustomerMsg = ""
                    showNewThreadDialog = false
                }) { Text("Open Thread") }
            },
            dismissButton = { TextButton(onClick = { showNewThreadDialog = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Customer Inbox & AI Chat",
                subtitle = "Bangla, English & Banglish replies • Vision product match • Human Takeover",
                actionLabel = "+ Message",
                onAction = { showNewThreadDialog = true }
            )
        }

        if (conversations.isEmpty()) {
            item {
                Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Inbox Clear", style = MaterialTheme.typography.titleMedium)
                        Text("Tap '+ Message' to test a Bangla/Banglish customer inquiry or connect your THIZ Messenger Page.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(conversations, key = { it.id }) { conv ->
                        FilterChip(
                            selected = activeConv?.id == conv.id,
                            onClick = { vm.selectConversation(conv.id) },
                            label = {
                                Text(
                                    "${conv.customerName}${if (conv.humanTakeover) " [Human]" else ""}",
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }

            if (activeConv != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(activeConv.customerName, style = MaterialTheme.typography.titleMedium)
                                    Text("Intent: ${activeConv.intent}", style = MaterialTheme.typography.labelSmall, color = ThizCyan)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = activeConv.humanTakeover,
                                        onClick = { vm.toggleHumanTakeover(activeConv) },
                                        label = { Text(if (activeConv.humanTakeover) "Takeover ON" else "Takeover") }
                                    )
                                    FilterChip(
                                        selected = activeConv.resolved,
                                        onClick = { vm.markConversationResolved(activeConv) },
                                        label = { Text(if (activeConv.resolved) "Resolved" else "Resolve") }
                                    )
                                }
                            }

                            HorizontalDivider()

                            messages.forEach { msg ->
                                val isCustomer = msg.sender == "CUSTOMER"
                                Surface(
                                    color = if (isCustomer) MaterialTheme.colorScheme.surfaceVariant
                                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(10.dp)) {
                                        Text(msg.sender, style = MaterialTheme.typography.labelSmall, color = if (isCustomer) ThizAmber else ThizEmerald)
                                        Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                ) {
                                    Icon(Icons.Default.ImageSearch, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (attachedPhotoUri != null) "Photo Attached" else "Product Photo")
                                }
                                Button(
                                    onClick = {
                                        val latestCust = messages.lastOrNull { it.sender == "CUSTOMER" }?.text ?: activeConv.lastMessage
                                        vm.analyzeInboxMessage(context, activeConv, latestCust, attachedPhotoUri)
                                    },
                                    enabled = !activeConv.humanTakeover,
                                    modifier = Modifier.weight(1f).testTag("inbox_ai_suggest_btn")
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (activeConv.humanTakeover) "AI Paused" else "AI Identify & Draft")
                                }
                            }

                            if (suggestion != null) {
                                val s = suggestion!!
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(1.dp, ThizCyan.copy(alpha = 0.5f))
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("AI Match: ${s.matchedProductName.ifBlank { "Clarification Needed" }} (${s.detectedLanguage})", style = MaterialTheme.typography.labelMedium, color = ThizCyan)
                                        Text(s.suggestedReply, style = MaterialTheme.typography.bodyMedium)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { vm.sendConversationReply(activeConv, s.suggestedReply, asOwner = false) },
                                                enabled = !activeConv.humanTakeover
                                            ) {
                                                Text("Send AI Reply")
                                            }
                                            OutlinedButton(onClick = { ownerDraftReply = s.suggestedReply }) {
                                                Text("Edit")
                                            }
                                            if (s.draftOrderDetected || s.matchedProductId.isNotBlank()) {
                                                FilledTonalButton(onClick = { vm.createDraftOrderFromInbox(activeConv, s) }) {
                                                    Text("Draft Order")
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = ownerDraftReply,
                                    onValueChange = { ownerDraftReply = it },
                                    label = { Text("Send Owner Reply") },
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        vm.sendConversationReply(activeConv, ownerDraftReply, asOwner = true)
                                        ownerDraftReply = ""
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send owner message", tint = ThizEmerald)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
