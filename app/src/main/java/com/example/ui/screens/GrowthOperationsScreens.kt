package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.signOut
import com.example.model.*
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
fun ResearchTrendsScreen(
    vm: ThizViewModel,
    reports: List<BusinessReport>
) {
    var topic by remember { mutableStateOf("Trending Facebook ecommerce products in Bangladesh") }
    val latestResearch by vm.lastTrendResearch.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Research & Trends",
                subtitle = "10-point Bangladesh growth & competitor opportunity analysis (facts vs predictions separated)"
            )
        }

        item {
            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Research Prompt or Niche") },
                        modifier = Modifier.fillMaxWidth().testTag("research_topic_input")
                    )
                    Button(
                        onClick = { vm.runTrendResearch(topic) },
                        modifier = Modifier.fillMaxWidth().testTag("research_run_btn")
                    ) {
                        Icon(Icons.Default.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Run Research & Growth Analysis")
                    }
                }
            }
        }

        if (latestResearch != null) {
            val r = latestResearch!!
            item {
                Card(border = BorderStroke(1.dp, ThizCyan.copy(alpha = 0.5f))) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(r.ideaTitle, style = MaterialTheme.typography.titleMedium, color = ThizCyan)
                        Text("1. Why Trending: ${r.whyTrending}", style = MaterialTheme.typography.bodySmall)
                        Text("2. Audience: ${r.targetAudience}", style = MaterialTheme.typography.bodySmall)
                        Text("3. Est. Demand: ${r.estimatedDemand}", style = MaterialTheme.typography.bodySmall)
                        Text("4. Competitors: ${r.competitorActivity}", style = MaterialTheme.typography.bodySmall)
                        Text("5. Opportunity: ${r.marketingOpportunity}", style = MaterialTheme.typography.bodySmall)
                        Text("6. Content Angle: ${r.suggestedContent}", style = MaterialTheme.typography.bodySmall)
                        Text("7. Difficulty: ${r.estimatedDifficulty} | Risks: ${r.potentialRisks}", style = MaterialTheme.typography.bodySmall)
                        Text("8. Next Action: ${r.nextAction}", style = MaterialTheme.typography.bodySmall, color = ThizEmerald)
                        HorizontalDivider()
                        Text("Verified Basis: ${r.verifiedBasis}", style = MaterialTheme.typography.labelSmall)
                        Text("AI Prediction Notice: ${r.aiPredictionsNote}", style = MaterialTheme.typography.labelSmall, color = ThizAmber)
                    }
                }
            }
        }

        val trendReports = reports.filter { it.reportType == ReportType.TREND_RESEARCH.name }
        if (trendReports.isNotEmpty()) {
            item { Text("Archived Research Reports", style = MaterialTheme.typography.titleMedium) }
            items(trendReports, key = { it.id }) { rep ->
                Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(rep.title, style = MaterialTheme.typography.titleSmall)
                        Text(rep.summary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun AnalyticsReportsScreen(
    vm: ThizViewModel,
    products: List<Product>,
    orders: List<Order>,
    agentLogs: List<AgentLog>,
    reports: List<BusinessReport>
) {
    val delivered = orders.filter { it.status == OrderStatus.DELIVERED.name }
    val active = orders.filter { it.status != OrderStatus.CANCELLED.name && it.status != OrderStatus.RETURNED.name }
    val realizedRevenue = delivered.sumOf { it.totalAmount }
    val pipelineRevenue = active.sumOf { it.totalAmount }
    val estProfit = active.sumOf { o ->
        val cost = products.firstOrNull { it.id == o.productId }?.costPrice ?: 0.0
        (o.unitPrice - cost) * o.quantity
    }
    val completedTasks = agentLogs.count { it.status == "COMPLETED" }
    val failedTasks = agentLogs.count { it.status == "FAILED" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Analytics & CEO Reports",
                subtitle = "Verified actuals vs estimated gross margin",
                actionLabel = "Generate Report",
                onAction = { vm.generateDailyCeoReport() }
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard("Realized Revenue", "৳${realizedRevenue.roundToInt()}", "${delivered.size} delivered", Icons.Default.CheckCircle, ThizEmerald, Modifier.weight(1f))
                KpiCard("Est. Gross Profit", "৳${estProfit.roundToInt()}", "Pipeline: ৳${pipelineRevenue.roundToInt()}", Icons.Default.Assessment, ThizCyan, Modifier.weight(1f))
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard("AI Tasks Done", "$completedTasks", "$failedTasks failed", Icons.Default.Memory, ThizEmerald, Modifier.weight(1f))
                KpiCard("Top Seller", products.maxByOrNull { it.soldQty }?.name?.take(18) ?: "N/A", "By sold units", Icons.Default.Star, ThizAmber, Modifier.weight(1f))
            }
        }

        item { Text("CEO Daily & Strategic Reports", style = MaterialTheme.typography.titleMedium) }
        items(reports, key = { it.id }) { rep ->
            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(rep.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusBadge(rep.reportType, ThizCyan)
                    }
                    Text(rep.summary, style = MaterialTheme.typography.bodySmall)
                    if (rep.verifiedFacts.isNotBlank()) {
                        Text("Verified Facts: ${rep.verifiedFacts}", style = MaterialTheme.typography.labelSmall, color = ThizEmerald)
                    }
                    if (rep.aiPredictions.isNotBlank()) {
                        Text("Estimates: ${rep.aiPredictions}", style = MaterialTheme.typography.labelSmall, color = ThizAmber)
                    }
                    if (rep.priorities.isNotBlank()) {
                        Text("Next Priorities: ${rep.priorities}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun AiProvidersScreen() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "AI Provider Connection Center",
                subtitle = "Intelligent router & transient failover across models (respects provider billing & limits)"
            )
        }

        items(AiWorkforceCatalog.providerCatalog, key = { it.id }) { provider ->
            Card(border = BorderStroke(1.dp, if (provider.activeInRuntime) ThizEmerald.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(provider.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        StatusBadge(
                            text = if (provider.activeInRuntime) "ACTIVE" else "EXTERNAL ADAPTER",
                            color = if (provider.activeInRuntime) ThizEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text("Auth: ${provider.authMethod}", style = MaterialTheme.typography.labelSmall, color = ThizCyan)
                    Text("Model: ${provider.defaultModel}", style = MaterialTheme.typography.bodySmall)
                    Text("Capabilities: ${provider.capabilities.joinToString(" • ")}", style = MaterialTheme.typography.bodySmall)
                    Text(provider.quotaNote, style = MaterialTheme.typography.labelSmall, color = ThizAmber)
                }
            }
        }

        item {
            SectionHeader("Intelligent Task Routing Matrix", "Automatic split-timeout failover on 429/503/timeout")
        }

        items(AiWorkforceCatalog.routingTable) { rule ->
            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(rule.taskType, style = MaterialTheme.typography.titleSmall)
                    Text("Capability: ${rule.preferredCapability}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Primary: ${rule.primaryModel}  →  Fallback: ${rule.fallbackModel}", style = MaterialTheme.typography.labelSmall, color = ThizEmerald)
                }
            }
        }
    }
}

@Composable
fun ApprovalsScreen(
    vm: ThizViewModel,
    approvals: List<ApprovalItem>
) {
    var editingItem by remember { mutableStateOf<ApprovalItem?>(null) }
    var editedPreview by remember { mutableStateOf("") }

    if (editingItem != null) {
        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = { Text("Edit Before Approving") },
            text = {
                OutlinedTextField(
                    value = editedPreview,
                    onValueChange = { editedPreview = it },
                    label = { Text("Action Content / Caption") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.approveItem(editingItem!!, editedPreview)
                    editingItem = null
                }) { Text("Save & Approve") }
            },
            dismissButton = { TextButton(onClick = { editingItem = null }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Approvals & Notifications",
                subtitle = "${approvals.count { it.status == ApprovalStatus.PENDING.name }} pending owner decisions"
            )
        }

        if (approvals.isEmpty()) {
            item {
                Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("No Pending Approvals", style = MaterialTheme.typography.titleMedium)
                        Text("Risky AI actions (publishing posts, discounts, price edits, uncertain orders) appear here for your approval.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        } else {
            items(approvals, key = { it.id }) { item ->
                val riskColor = when (item.riskLevel) {
                    "HIGH" -> ThizRose
                    "MEDIUM" -> ThizAmber
                    else -> ThizEmerald
                }
                val isPending = item.status == ApprovalStatus.PENDING.name
                Card(border = BorderStroke(1.dp, if (isPending) riskColor.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusBadge(if (isPending) "${item.riskLevel} RISK" else item.status, if (isPending) riskColor else ThizCyan)
                        }
                        Text("Agent: ${item.responsibleAgent} • ${item.actionType}", style = MaterialTheme.typography.labelSmall, color = ThizCyan)
                        Text("Reason: ${item.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                            Text(item.previewText, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp).fillMaxWidth())
                        }
                        if (isPending) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { vm.approveItem(item) },
                                    modifier = Modifier.testTag("approve_btn_${item.id}")
                                ) { Text("Approve") }
                                OutlinedButton(onClick = {
                                    editedPreview = item.previewText
                                    editingItem = item
                                }) { Text("Edit") }
                                TextButton(onClick = { vm.rejectItem(item) }) { Text("Reject", color = ThizRose) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AutomationScreen(
    vm: ThizViewModel,
    automations: List<AutomationWorkflow>
) {
    var title by remember { mutableStateOf("") }
    var rule by remember { mutableStateOf("") }
    var schedule by remember { mutableStateOf("Daily 09:00 AM") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Automation & Schedule",
                subtitle = "Create scheduled & event-triggered workflows (runs while app/backend services are active)"
            )
        }

        item {
            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Workflow Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = rule,
                        onValueChange = { rule = it },
                        label = { Text("Natural-Language Rule") },
                        placeholder = { Text("e.g., Every morning, find three marketing ideas") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = schedule, onValueChange = { schedule = it }, label = { Text("Schedule / Trigger") }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        vm.saveAutomation(title, rule, schedule)
                        title = ""; rule = ""
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Create Automation")
                    }
                }
            }
        }

        items(automations, key = { it.id }) { wf ->
            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(wf.title, style = MaterialTheme.typography.titleMedium)
                            Text("${wf.scheduleLabel} • Runs: ${wf.runCount}", style = MaterialTheme.typography.labelSmall, color = ThizCyan)
                        }
                        Switch(checked = wf.active, onCheckedChange = { vm.toggleAutomation(wf) })
                    }
                    Text(wf.triggerRule, style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Status: ${wf.lastRunStatus}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FilledTonalButton(onClick = { vm.executeAutomationNow(wf) }) { Text("Run Now") }
                    }
                }
            }
        }
    }
}

@Composable
fun TrainingKnowledgeScreen(
    vm: ThizViewModel,
    knowledge: List<KnowledgeEntry>
) {
    var correctionInput by remember { mutableStateOf("") }
    var manualTitle by remember { mutableStateOf("") }
    var manualContent by remember { mutableStateOf("") }
    var showManualDialog by remember { mutableStateOf(false) }

    if (showManualDialog) {
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            title = { Text("Add Business Knowledge / Policy") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = manualTitle, onValueChange = { manualTitle = it }, label = { Text("Title") })
                    OutlinedTextField(value = manualContent, onValueChange = { manualContent = it }, label = { Text("Policy / Fact Content") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.saveManualKnowledge(KnowledgeEntry(title = manualTitle, content = manualContent, category = "Policy", instructionType = "POLICY"))
                    manualTitle = ""; manualContent = ""; showManualDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showManualDialog = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Training & Knowledge Base",
                subtitle = "Correct agents in plain language; versioned rules persist across tasks",
                actionLabel = "+ Policy",
                onAction = { showManualDialog = true }
            )
        }

        item {
            Card(border = BorderStroke(1.dp, ThizEmerald.copy(alpha = 0.5f))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Train Agents with Corrections", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = correctionInput,
                        onValueChange = { correctionInput = it },
                        label = { Text("Owner Correction") },
                        placeholder = { Text("e.g., Don't use too much text in marketing images") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("training_correction_input")
                    )
                    Button(
                        onClick = {
                            vm.submitOwnerTrainingCorrection(correctionInput)
                            correctionInput = ""
                        },
                        modifier = Modifier.fillMaxWidth().testTag("training_submit_btn")
                    ) {
                        Text("Teach Workforce (Permanent vs One-Time)")
                    }
                }
            }
        }

        items(knowledge, key = { it.id }) { entry ->
            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${entry.title} (v${entry.version})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusBadge(entry.instructionType, ThizCyan)
                    }
                    Text(entry.content, style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${entry.source} • Target: ${entry.targetAgentId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        IconButton(onClick = { vm.deleteKnowledge(entry.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Remove rule", tint = ThizRose)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsSecurityScreen(
    vm: ThizViewModel,
    productsCount: Int,
    ordersCount: Int,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val config by vm.businessConfig.collectAsState()

    var dhakaCharge by remember(config.dhakaDeliveryCharge) { mutableStateOf(config.dhakaDeliveryCharge.toInt().toString()) }
    var outsideCharge by remember(config.outsideDhakaDeliveryCharge) { mutableStateOf(config.outsideDhakaDeliveryCharge.toInt().toString()) }
    var autoReply by remember(config.autoReplyEnabled) { mutableStateOf(config.autoReplyEnabled) }
    var showBackupDialog by remember { mutableStateOf(false) }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text("THIZ Vault Snapshot") },
            text = {
                Text(
                    "Owner UID: ${vm.currentUserId}\n" +
                        "Catalog Products: $productsCount\n" +
                        "Recorded Orders: $ordersCount\n" +
                        "Storage: Cloud Firestore Enterprise (Encrypted in transit & at rest)\n" +
                        "Facebook Token: Android Keystore AES-256-GCM"
                )
            },
            confirmButton = { TextButton(onClick = { showBackupDialog = false }) { Text("Done") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader("Settings & Security", "Owner controls, delivery policy, theme & emergency stop")
        }

        item {
            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Executive Dark Theme", style = MaterialTheme.typography.titleSmall)
                            Text("Switch between Obsidian Dark & Slate Light", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = config.darkMode, onCheckedChange = { vm.toggleDarkMode() })
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Global Emergency STOP", style = MaterialTheme.typography.titleSmall, color = ThizRose)
                            Text("Immediately pauses all automated AI actions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = config.emergencyStop, onCheckedChange = { vm.toggleEmergencyStop() })
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Auto-Draft Messenger Replies", style = MaterialTheme.typography.titleSmall)
                            Text("Respects per-thread Human Takeover pause", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = autoReply, onCheckedChange = { autoReply = it })
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dhakaCharge,
                            onValueChange = { dhakaCharge = it },
                            label = { Text("Inside Dhaka (৳)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = outsideCharge,
                            onValueChange = { outsideCharge = it },
                            label = { Text("Outside Dhaka (৳)") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = {
                            vm.updateDeliveryCharges(
                                dhakaCharge.toDoubleOrNull() ?: 70.0,
                                outsideCharge.toDoubleOrNull() ?: 130.0,
                                autoReply
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Business Policy")
                    }
                }
            }
        }

        item {
            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Security, Backup & Cloud Continuity", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "THIZ data persists in Cloud Firestore under your owner UID. Continuous 24/7 automation when your mobile device is offline requires a dedicated hosted worker.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showBackupDialog = true }, modifier = Modifier.weight(1f)) {
                            Text("Backup Status")
                        }
                        Button(
                            onClick = {
                                signOut(credentialManager, scope, onSignOutComplete = onSignedOut)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ThizRose),
                            modifier = Modifier.weight(1f).testTag("sign_out_button")
                        ) {
                            Text("Sign Out")
                        }
                    }
                }
            }
        }
    }
}
