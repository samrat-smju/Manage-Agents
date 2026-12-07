package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.AllSectionsLauncherGrid
import com.example.ui.components.ThizTopStatusBar
import com.example.ui.components.sectionIcon
import com.example.ui.screens.*
import kotlinx.coroutines.launch

@Composable
fun ThizMainShell(
    vm: ThizViewModel,
    onSignedOut: () -> Unit
) {
    val config by vm.businessConfig.collectAsState()
    val productsState by vm.productsState.collectAsState()
    val stockMovementsState by vm.stockMovementsState.collectAsState()
    val ordersState by vm.ordersState.collectAsState()
    val customersState by vm.customersState.collectAsState()
    val conversationsState by vm.conversationsState.collectAsState()
    val agentsState by vm.agentsState.collectAsState()
    val agentLogsState by vm.agentLogsState.collectAsState()
    val approvalsState by vm.approvalsState.collectAsState()
    val campaignsState by vm.campaignsState.collectAsState()
    val automationsState by vm.automationsState.collectAsState()
    val knowledgeState by vm.knowledgeState.collectAsState()
    val reportsState by vm.reportsState.collectAsState()
    val opState by vm.opState.collectAsState()

    val products = (productsState as? StreamState.Success)?.data.orEmpty()
    val stockMovements = (stockMovementsState as? StreamState.Success)?.data.orEmpty()
    val orders = (ordersState as? StreamState.Success)?.data.orEmpty()
    val customers = (customersState as? StreamState.Success)?.data.orEmpty()
    val conversations = (conversationsState as? StreamState.Success)?.data.orEmpty()
    val agents = (agentsState as? StreamState.Success)?.data.orEmpty()
    val agentLogs = (agentLogsState as? StreamState.Success)?.data.orEmpty()
    val approvals = (approvalsState as? StreamState.Success)?.data.orEmpty()
    val campaigns = (campaignsState as? StreamState.Success)?.data.orEmpty()
    val automations = (automationsState as? StreamState.Success)?.data.orEmpty()
    val knowledge = (knowledgeState as? StreamState.Success)?.data.orEmpty()
    val reports = (reportsState as? StreamState.Success)?.data.orEmpty()

    val activeAgentCount = agents.count { it.status == AgentStatus.ACTIVE.name || it.status == AgentStatus.WORKING.name }
    val pendingApprovalCount = approvals.count { it.status == ApprovalStatus.PENDING.name }
    val unreadInboxCount = conversations.sumOf { it.unreadCount }.toInt()

    var currentSection by remember { mutableStateOf(ThizSection.DASHBOARD) }
    var showLauncherGrid by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(opState) {
        when (val s = opState) {
            is OpUiState.Success -> {
                snackbarHostState.showSnackbar(s.message)
                vm.clearOpState()
            }
            is OpUiState.Error -> {
                snackbarHostState.showSnackbar(s.message)
                vm.clearOpState()
            }
            else -> {}
        }
    }

    // BackHandler returns to Dashboard from any secondary section or launcher grid
    BackHandler(enabled = showLauncherGrid || currentSection != ThizSection.DASHBOARD) {
        if (showLauncherGrid) {
            showLauncherGrid = false
        } else {
            currentSection = ThizSection.DASHBOARD
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 840.dp

        val navigateTo: (ThizSection) -> Unit = { target ->
            showLauncherGrid = false
            currentSection = target
            scope.launch { drawerState.close() }
        }

        val drawerContent: @Composable () -> Unit = {
            ModalDrawerSheet(modifier = Modifier.widthIn(max = 280.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        "THIZ DEPARTMENTS (16)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    ThizSection.entries.forEach { section ->
                        NavigationDrawerItem(
                            icon = { Icon(sectionIcon(section), contentDescription = null) },
                            label = { Text(section.title) },
                            badge = {
                                if (section == ThizSection.APPROVALS && pendingApprovalCount > 0) {
                                    Badge { Text("$pendingApprovalCount") }
                                } else if (section == ThizSection.CUSTOMER_INBOX && unreadInboxCount > 0) {
                                    Badge { Text("$unreadInboxCount") }
                                }
                            },
                            selected = !showLauncherGrid && currentSection == section,
                            onClick = { navigateTo(section) },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                    }
                }
            }
        }

        val mainScaffold: @Composable () -> Unit = {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        ThizTopStatusBar(
                            currentSection = currentSection,
                            config = config,
                            activeAgentCount = activeAgentCount,
                            pendingApprovalCount = pendingApprovalCount,
                            showMenuButton = !isWideScreen,
                            onMenuClick = { scope.launch { drawerState.open() } },
                            onFacebookClick = { navigateTo(ThizSection.FACEBOOK_MANAGER) },
                            onApprovalsClick = { navigateTo(ThizSection.APPROVALS) },
                            onEmergencyStopClick = { vm.toggleEmergencyStop() }
                        )
                        if (opState is OpUiState.Working) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                },
                bottomBar = {
                    if (!isWideScreen) {
                        NavigationBar {
                            NavigationBarItem(
                                selected = !showLauncherGrid && currentSection == ThizSection.DASHBOARD,
                                onClick = { navigateTo(ThizSection.DASHBOARD) },
                                icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                                label = { Text("Home") },
                                modifier = Modifier.testTag("bottom_nav_home")
                            )
                            NavigationBarItem(
                                selected = !showLauncherGrid && currentSection == ThizSection.CEO_COMMAND,
                                onClick = { navigateTo(ThizSection.CEO_COMMAND) },
                                icon = { Icon(Icons.Default.Terminal, contentDescription = "CEO Command") },
                                label = { Text("CEO") },
                                modifier = Modifier.testTag("bottom_nav_ceo")
                            )
                            NavigationBarItem(
                                selected = !showLauncherGrid && currentSection == ThizSection.MARKETING_STUDIO,
                                onClick = { navigateTo(ThizSection.MARKETING_STUDIO) },
                                icon = { Icon(sectionIcon(ThizSection.MARKETING_STUDIO), contentDescription = "Studio") },
                                label = { Text("Studio") },
                                modifier = Modifier.testTag("bottom_nav_studio")
                            )
                            NavigationBarItem(
                                selected = !showLauncherGrid && currentSection == ThizSection.CUSTOMER_INBOX,
                                onClick = { navigateTo(ThizSection.CUSTOMER_INBOX) },
                                icon = {
                                    BadgedBox(badge = { if (unreadInboxCount > 0) Badge { Text("$unreadInboxCount") } }) {
                                        Icon(sectionIcon(ThizSection.CUSTOMER_INBOX), contentDescription = "Inbox")
                                    }
                                },
                                label = { Text("Inbox") },
                                modifier = Modifier.testTag("bottom_nav_inbox")
                            )
                            NavigationBarItem(
                                selected = showLauncherGrid,
                                onClick = { showLauncherGrid = !showLauncherGrid },
                                icon = { Icon(Icons.Default.Apps, contentDescription = "All 16 Modules") },
                                label = { Text("All (16)") },
                                modifier = Modifier.testTag("bottom_nav_all")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideScreen) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight().verticalScroll(rememberScrollState())
                        ) {
                            ThizSection.entries.forEach { section ->
                                NavigationRailItem(
                                    selected = currentSection == section,
                                    onClick = { navigateTo(section) },
                                    icon = { Icon(sectionIcon(section), contentDescription = section.title) },
                                    label = { Text(section.shortTitle) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        if (showLauncherGrid) {
                            AllSectionsLauncherGrid(
                                pendingApprovals = pendingApprovalCount,
                                unreadInbox = unreadInboxCount,
                                onSelectSection = navigateTo
                            )
                        } else {
                            when (currentSection) {
                                ThizSection.DASHBOARD -> DashboardScreen(
                                    vm = vm,
                                    products = products,
                                    orders = orders,
                                    customers = customers,
                                    conversations = conversations,
                                    agents = agents,
                                    approvals = approvals,
                                    campaigns = campaigns,
                                    onNavigate = navigateTo
                                )
                                ThizSection.CEO_COMMAND -> CeoCommandCenterScreen(
                                    vm = vm,
                                    agentLogs = agentLogs,
                                    approvals = approvals,
                                    onNavigateToApprovals = { navigateTo(ThizSection.APPROVALS) }
                                )
                                ThizSection.AI_WORKFORCE -> AiWorkforceScreen(vm, agentsState)
                                ThizSection.MARKETING_STUDIO -> MarketingStudioScreen(vm, products, campaigns)
                                ThizSection.FACEBOOK_MANAGER -> FacebookManagerScreen(vm)
                                ThizSection.CUSTOMER_INBOX -> CustomerInboxScreen(vm, conversations, products)
                                ThizSection.PRODUCTS_INVENTORY -> ProductsInventoryScreen(vm, products, stockMovements)
                                ThizSection.ORDERS -> OrdersScreen(vm, orders, products)
                                ThizSection.CUSTOMERS_CRM -> CustomersCrmScreen(vm, customers)
                                ThizSection.RESEARCH_TRENDS -> ResearchTrendsScreen(vm, reports)
                                ThizSection.ANALYTICS_REPORTS -> AnalyticsReportsScreen(vm, products, orders, agentLogs, reports)
                                ThizSection.AI_PROVIDERS -> AiProvidersScreen()
                                ThizSection.APPROVALS -> ApprovalsScreen(vm, approvals)
                                ThizSection.AUTOMATION -> AutomationScreen(vm, automations)
                                ThizSection.TRAINING_KNOWLEDGE -> TrainingKnowledgeScreen(vm, knowledge)
                                ThizSection.SETTINGS_SECURITY -> SettingsSecurityScreen(
                                    vm = vm,
                                    productsCount = products.size,
                                    ordersCount = orders.size,
                                    onSignedOut = onSignedOut
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isWideScreen) {
            mainScaffold()
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = drawerContent
            ) {
                mainScaffold()
            }
        }
    }
}
