package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.*
import com.example.ui.StreamState
import com.example.ui.ThizSection
import com.example.ui.ThizViewModel
import com.example.ui.components.KpiCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ThizAmber
import com.example.ui.theme.ThizCyan
import com.example.ui.theme.ThizEmerald
import com.example.ui.theme.ThizRose
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    vm: ThizViewModel,
    products: List<Product>,
    orders: List<Order>,
    customers: List<Customer>,
    conversations: List<Conversation>,
    agents: List<AiAgentRecord>,
    approvals: List<ApprovalItem>,
    campaigns: List<MarketingCampaign>,
    onNavigate: (ThizSection) -> Unit
) {
    val config by vm.businessConfig.collectAsState()
    val pendingApprovals = approvals.count { it.status == ApprovalStatus.PENDING.name }
    val unreadMessages = conversations.sumOf { it.unreadCount }
    val nonCancelledOrders = orders.filter { it.status != OrderStatus.CANCELLED.name && it.status != OrderStatus.RETURNED.name }
    val deliveredOrders = orders.filter { it.status == OrderStatus.DELIVERED.name }
    val totalSales = nonCancelledOrders.sumOf { it.totalAmount }
    val deliveredRevenue = deliveredOrders.sumOf { it.totalAmount }
    val lowStock = products.filter { it.availableQty in 1L..4L }
    val outOfStock = products.filter { it.availableQty <= 0L }
    val activeAgents = agents.count { it.status == AgentStatus.ACTIVE.name || it.status == AgentStatus.WORKING.name }

    // Transparent Business Health Score calculation
    val inventoryScore = if (products.isEmpty()) 15 else ((products.count { it.availableQty >= 5L }.toFloat() / products.size) * 25).roundToInt()
    val responseScore = if (conversations.isEmpty()) 20 else ((conversations.count { it.resolved || it.unreadCount == 0L }.toFloat() / conversations.size) * 25).roundToInt()
    val fulfillmentScore = if (orders.isEmpty()) 15 else ((nonCancelledOrders.size.toFloat() / orders.size) * 25).roundToInt()
    val opsScore = if (config.emergencyStop) 5 else if (agents.isEmpty()) 15 else ((activeAgents.toFloat() / agents.size) * 25).roundToInt()
    val healthScore = (inventoryScore + responseScore + fulfillmentScore + opsScore).coerceIn(0, 100)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_thiz_banner_1796682437715),
                        contentDescription = "THIZ command banner",
                        contentScale = ContentScale.Crop,
                        alpha = 0.28f,
                        modifier = Modifier.matchParentSize()
                    )
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("THIZ COMMAND OVERVIEW", style = MaterialTheme.typography.labelMedium, color = ThizEmerald)
                                Text("Business Health: $healthScore / 100", style = MaterialTheme.typography.headlineSmall)
                            }
                            StatusBadge(
                                text = if (config.emergencyStop) "EMERGENCY STOP" else "AUTONOMOUS",
                                color = if (config.emergencyStop) ThizRose else ThizEmerald
                            )
                        }
                        LinearProgressIndicator(
                            progress = { healthScore / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = if (healthScore >= 70) ThizEmerald else ThizAmber
                        )
                        Text(
                            "Score formula: Inventory ($inventoryScore/25) + Inbox ($responseScore/25) + Orders ($fulfillmentScore/25) + AI Ops ($opsScore/25)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onNavigate(ThizSection.CEO_COMMAND) },
                                modifier = Modifier.testTag("dash_ceo_command_btn")
                            ) {
                                Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Command CEO")
                            }
                            OutlinedButton(onClick = { vm.generateDailyCeoReport() }) {
                                Icon(Icons.Default.Summarize, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Daily Report")
                            }
                        }
                    }
                }
            }
        }

        if (products.isEmpty() && orders.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)),
                    border = BorderStroke(1.dp, ThizCyan.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Workspace Ready — Live Data Empty", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Add your real products in Products & Inventory, or optionally load a clearly labeled [DEMO] Bangladesh e-commerce dataset to test all AI workflows.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { vm.loadDemoMode() },
                                modifier = Modifier.testTag("load_demo_mode_btn")
                            ) {
                                Text("Load [DEMO] Mode")
                            }
                            OutlinedButton(onClick = { onNavigate(ThizSection.PRODUCTS_INVENTORY) }) {
                                Text("Add Real Product")
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader("Today's Performance", "Live figures from Firestore (realized vs pipeline)")
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard(
                        title = "Total Order Value",
                        value = "৳${totalSales.roundToInt()}",
                        subtitle = "${nonCancelledOrders.size} active • ${deliveredOrders.size} delivered (৳${deliveredRevenue.roundToInt()})",
                        icon = Icons.Default.Payments,
                        accent = ThizEmerald,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(ThizSection.ORDERS) }
                    )
                    KpiCard(
                        title = "Pending Approvals",
                        value = "$pendingApprovals",
                        subtitle = "Owner sign-off queue",
                        icon = Icons.Default.FactCheck,
                        accent = if (pendingApprovals > 0) ThizAmber else ThizEmerald,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(ThizSection.APPROVALS) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard(
                        title = "Customer Inbox",
                        value = "${conversations.size} threads",
                        subtitle = "$unreadMessages unread messages",
                        icon = Icons.Default.Forum,
                        accent = ThizCyan,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(ThizSection.CUSTOMER_INBOX) }
                    )
                    KpiCard(
                        title = "Inventory Alerts",
                        value = "${lowStock.size + outOfStock.size}",
                        subtitle = "${lowStock.size} low • ${outOfStock.size} out of stock",
                        icon = Icons.Default.Inventory,
                        accent = if (lowStock.isNotEmpty() || outOfStock.isNotEmpty()) ThizRose else ThizEmerald,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(ThizSection.PRODUCTS_INVENTORY) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard(
                        title = "AI Workforce",
                        value = "$activeAgents / ${agents.size}",
                        subtitle = "4-level hierarchy active",
                        icon = Icons.Default.Groups,
                        accent = ThizEmerald,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(ThizSection.AI_WORKFORCE) }
                    )
                    KpiCard(
                        title = "CRM & Campaigns",
                        value = "${customers.size} / ${campaigns.size}",
                        subtitle = "Customers & creatives",
                        icon = Icons.Default.Campaign,
                        accent = ThizCyan,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(ThizSection.MARKETING_STUDIO) }
                    )
                }
            }
        }
    }
}

@Composable
fun CeoCommandCenterScreen(
    vm: ThizViewModel,
    agentLogs: List<AgentLog>,
    approvals: List<ApprovalItem>,
    onNavigateToApprovals: () -> Unit
) {
    var commandText by remember { mutableStateOf("") }
    val lastPlan by vm.lastCeoPlan.collectAsState()
    val pendingCount = approvals.count { it.status == ApprovalStatus.PENDING.name }

    val quickCommands = listOf(
        "Create a marketing campaign for our best in-stock product.",
        "Find today's trending product ideas in Bangladesh.",
        "Check available stock and list any low-stock items.",
        "Give me today's THIZ business report.",
        "Prepare tomorrow's Facebook posts for approval."
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "CEO Command Center",
                subtitle = "Give natural commands; CEO Agent delegates to departments & queues risky actions for approval"
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = commandText,
                        onValueChange = { commandText = it },
                        label = { Text("Instruct THIZ CEO Agent") },
                        placeholder = { Text("e.g., THIZ, prepare a marketing campaign for my watch...") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("ceo_command_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (pendingCount > 0) {
                            TextButton(onClick = onNavigateToApprovals) {
                                Text("$pendingCount pending approvals →")
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        Button(
                            onClick = {
                                val cmd = commandText.trim()
                                if (cmd.isNotEmpty()) {
                                    vm.runCeoCommand(cmd)
                                    commandText = ""
                                }
                            },
                            modifier = Modifier.testTag("ceo_command_send_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Execute Command")
                        }
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickCommands) { suggestion ->
                    AssistChip(
                        onClick = { commandText = suggestion },
                        label = { Text(suggestion, maxLines = 1) }
                    )
                }
            }
        }

        if (lastPlan != null) {
            val plan = lastPlan!!
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
                    border = BorderStroke(1.dp, ThizEmerald.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Department: ${plan.department}", style = MaterialTheme.typography.titleMedium, color = ThizEmerald)
                            StatusBadge(plan.providerUsed, ThizCyan)
                        }
                        Text("Assigned: ${plan.assignedAgents.joinToString(" • ")}", style = MaterialTheme.typography.labelSmall)
                        Text(plan.executionSummary, style = MaterialTheme.typography.bodyMedium)
                        if (plan.agentDialogue.isNotEmpty()) {
                            HorizontalDivider()
                            Text("Agent Coordination Feed", style = MaterialTheme.typography.labelMedium)
                            plan.agentDialogue.forEach { line ->
                                Text("• $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (plan.requiresApproval) {
                            Surface(color = ThizAmber.copy(alpha = 0.14f), shape = MaterialTheme.shapes.small) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Queued for Owner Approval: ${plan.approvalTitle}", style = MaterialTheme.typography.labelMedium, color = ThizAmber, modifier = Modifier.weight(1f))
                                    TextButton(onClick = onNavigateToApprovals) { Text("Review") }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader("Workforce Task History", "${agentLogs.size} recorded operations")
        }

        items(agentLogs.take(25), key = { it.id }) { log ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.agentName, style = MaterialTheme.typography.titleSmall)
                        StatusBadge(
                            text = log.status,
                            color = when (log.status) {
                                "COMPLETED" -> ThizEmerald
                                "PENDING_APPROVAL" -> ThizAmber
                                else -> ThizRose
                            }
                        )
                    }
                    Text("Cmd: ${log.command}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(log.summary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun AiWorkforceScreen(
    vm: ThizViewModel,
    agentsState: StreamState<List<AiAgentRecord>>
) {
    var selectedLevel by remember { mutableStateOf<Long?>(null) }
    var selectedAgent by remember { mutableStateOf<AiAgentRecord?>(null) }
    val agentChatReply by vm.agentChatReply.collectAsState()

    if (selectedAgent != null) {
        val current = (agentsState as? StreamState.Success)?.data?.firstOrNull { it.id == selectedAgent!!.id } ?: selectedAgent!!
        AgentDetailDialog(
            agent = current,
            latestReply = if (agentChatReply?.first == current.id) agentChatReply?.second else null,
            onDismiss = { selectedAgent = null },
            onSetStatus = { vm.setAgentStatus(current, it) },
            onSaveInstructions = { vm.updateAgentInstructions(current, it) },
            onAskAgent = { vm.chatWithAgent(current, it) }
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = "THIZ 4-Level AI Workforce",
            subtitle = "Level 1 CEO • Level 2 Managers • Level 3 Specialists • Level 4 Execution Tools"
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = selectedLevel == null,
                    onClick = { selectedLevel = null },
                    label = { Text("All Levels") }
                )
            }
            listOf(1L to "L1 CEO", 2L to "L2 Managers", 3L to "L3 Specialists", 4L to "L4 Tools").forEach { (lvl, lbl) ->
                item {
                    FilterChip(
                        selected = selectedLevel == lvl,
                        onClick = { selectedLevel = lvl },
                        label = { Text(lbl) }
                    )
                }
            }
        }

        when (agentsState) {
            is StreamState.Loading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is StreamState.Error -> Text(agentsState.message, color = MaterialTheme.colorScheme.error)
            is StreamState.Success -> {
                val filtered = agentsState.data.filter { selectedLevel == null || it.level == selectedLevel }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filtered, key = { it.id }) { agent ->
                        val statusEnum = AgentStatus.safeParse(agent.status)
                        val color = when (statusEnum) {
                            AgentStatus.ACTIVE, AgentStatus.WORKING -> ThizEmerald
                            AgentStatus.PAUSED -> ThizAmber
                            AgentStatus.STOPPED -> ThizRose
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().clickable { selectedAgent = agent }
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("L${agent.level} • ${agent.department}", style = MaterialTheme.typography.labelSmall, color = ThizCyan)
                                        Text(agent.name, style = MaterialTheme.typography.titleMedium)
                                    }
                                    StatusBadge(statusEnum.label, color)
                                }
                                Text(agent.role, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Model: ${agent.assignedProvider}", style = MaterialTheme.typography.labelSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(onClick = { vm.setAgentStatus(agent, AgentStatus.ACTIVE) }) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = "Start ${agent.name}", tint = ThizEmerald)
                                        }
                                        IconButton(onClick = { vm.setAgentStatus(agent, AgentStatus.PAUSED) }) {
                                            Icon(Icons.Default.Pause, contentDescription = "Pause ${agent.name}", tint = ThizAmber)
                                        }
                                        IconButton(onClick = { vm.setAgentStatus(agent, AgentStatus.STOPPED) }) {
                                            Icon(Icons.Default.Stop, contentDescription = "Stop ${agent.name}", tint = ThizRose)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgentDetailDialog(
    agent: AiAgentRecord,
    latestReply: String?,
    onDismiss: () -> Unit,
    onSetStatus: (AgentStatus) -> Unit,
    onSaveInstructions: (String) -> Unit,
    onAskAgent: (String) -> Unit
) {
    var instructions by remember(agent.id) { mutableStateOf(agent.instructions) }
    var chatInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(agent.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Level ${agent.level} • ${agent.department} • ${agent.assignedProvider}", style = MaterialTheme.typography.labelSmall, color = ThizCyan)
                Text(agent.role, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(onClick = { onSetStatus(AgentStatus.ACTIVE) }) { Text("Start") }
                    FilledTonalButton(onClick = { onSetStatus(AgentStatus.PAUSED) }) { Text("Pause") }
                    FilledTonalButton(onClick = { onSetStatus(AgentStatus.STOPPED) }) { Text("Stop") }
                }
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Agent Standing Instructions") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = { onSaveInstructions(instructions) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Save Instructions")
                }
                HorizontalDivider()
                OutlinedTextField(
                    value = chatInput,
                    onValueChange = { chatInput = it },
                    label = { Text("Direct Message to ${agent.name}") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = {
                    if (chatInput.isNotBlank()) {
                        onAskAgent(chatInput)
                        chatInput = ""
                    }
                }, modifier = Modifier.fillMaxWidth()) {
                    Text("Ask Agent")
                }
                if (!latestReply.isNullOrBlank()) {
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                        Text(latestReply, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
