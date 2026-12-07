package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BusinessConfig
import com.example.model.FacebookConnectionStatus
import com.example.ui.StreamState
import com.example.ui.ThizSection
import com.example.ui.theme.ThizAmber
import com.example.ui.theme.ThizCyan
import com.example.ui.theme.ThizEmerald
import com.example.ui.theme.ThizRose
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatusBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (actionLabel != null && onAction != null) {
            FilledTonalButton(onClick = onAction, modifier = Modifier.heightIn(min = 40.dp)) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun <T> StreamStateView(
    state: StreamState<List<T>>,
    emptyTitle: String,
    emptyHint: String,
    emptyActionLabel: String? = null,
    onEmptyAction: (() -> Unit)? = null,
    content: @Composable (List<T>) -> Unit
) {
    when (state) {
        is StreamState.Loading -> {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is StreamState.Error -> {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.message,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
        is StreamState.Success -> {
            if (state.data.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Inbox,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(emptyTitle, style = MaterialTheme.typography.titleMedium)
                        Text(
                            emptyHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (emptyActionLabel != null && onEmptyAction != null) {
                            Spacer(Modifier.height(4.dp))
                            Button(onClick = onEmptyAction) {
                                Text(emptyActionLabel)
                            }
                        }
                    }
                }
            } else {
                content(state.data)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThizTopStatusBar(
    currentSection: ThizSection,
    config: BusinessConfig,
    activeAgentCount: Int,
    pendingApprovalCount: Int,
    showMenuButton: Boolean,
    onMenuClick: () -> Unit,
    onFacebookClick: () -> Unit,
    onApprovalsClick: () -> Unit,
    onEmergencyStopClick: () -> Unit
) {
    var timeLabel by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("dd MMM • HH:mm", Locale.getDefault())
        while (true) {
            timeLabel = fmt.format(Date())
            delay(30_000L)
        }
    }

    val fbStatus = FacebookConnectionStatus.safeParse(config.facebookStatus)
    val fbColor = when (fbStatus) {
        FacebookConnectionStatus.CONNECTED -> ThizEmerald
        FacebookConnectionStatus.RECONNECTING -> ThizCyan
        FacebookConnectionStatus.TOKEN_EXPIRED, FacebookConnectionStatus.PERMISSION_REQUIRED -> ThizAmber
        FacebookConnectionStatus.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (showMenuButton) {
                        IconButton(
                            onClick = onMenuClick,
                            modifier = Modifier.testTag("nav_menu_button")
                        ) {
                            Icon(Icons.Default.Menu, contentDescription = "Open THIZ sections menu")
                        }
                    }
                    Image(
                        painter = painterResource(id = R.drawable.thiz_app_icon_1796682437298),
                        contentDescription = "THIZ logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("THIZ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                currentSection.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            "$timeLabel • ${config.activeProvider}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BadgedBox(
                        badge = {
                            if (pendingApprovalCount > 0) {
                                Badge { Text(pendingApprovalCount.toString()) }
                            }
                        }
                    ) {
                        IconButton(
                            onClick = onApprovalsClick,
                            modifier = Modifier.testTag("top_approvals_button")
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = "Pending approvals")
                        }
                    }

                    FilledTonalButton(
                        onClick = onEmergencyStopClick,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (config.emergencyStop) ThizRose else ThizRose.copy(alpha = 0.14f),
                            contentColor = if (config.emergencyStop) Color.White else ThizRose
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("emergency_stop_button")
                    ) {
                        Icon(
                            if (config.emergencyStop) Icons.Default.PlayArrow else Icons.Default.StopCircle,
                            contentDescription = "Emergency Stop",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (config.emergencyStop) "RESUME" else "STOP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(
                    text = "FB: ${config.facebookPageName} (${fbStatus.label})",
                    color = fbColor,
                    modifier = Modifier.clickable(onClick = onFacebookClick)
                )
                StatusBadge(
                    text = if (config.emergencyStop) "PAUSED (STOP)" else "AI: $activeAgentCount Active",
                    color = if (config.emergencyStop) ThizRose else ThizEmerald
                )
            }
        }
    }
}

fun sectionIcon(section: ThizSection): ImageVector = when (section) {
    ThizSection.DASHBOARD -> Icons.Default.Dashboard
    ThizSection.CEO_COMMAND -> Icons.Default.Terminal
    ThizSection.AI_WORKFORCE -> Icons.Default.Groups
    ThizSection.MARKETING_STUDIO -> Icons.Default.Brush
    ThizSection.FACEBOOK_MANAGER -> Icons.Default.Share
    ThizSection.CUSTOMER_INBOX -> Icons.AutoMirrored.Filled.Chat
    ThizSection.PRODUCTS_INVENTORY -> Icons.Default.Inventory2
    ThizSection.ORDERS -> Icons.Default.ShoppingBag
    ThizSection.CUSTOMERS_CRM -> Icons.Default.Contacts
    ThizSection.RESEARCH_TRENDS -> Icons.Default.TrendingUp
    ThizSection.ANALYTICS_REPORTS -> Icons.Default.Analytics
    ThizSection.AI_PROVIDERS -> Icons.Default.Hub
    ThizSection.APPROVALS -> Icons.Default.FactCheck
    ThizSection.AUTOMATION -> Icons.Default.Schedule
    ThizSection.TRAINING_KNOWLEDGE -> Icons.Default.Psychology
    ThizSection.SETTINGS_SECURITY -> Icons.Default.Security
}

@Composable
fun AllSectionsLauncherGrid(
    pendingApprovals: Int,
    unreadInbox: Int,
    onSelectSection: (ThizSection) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(156.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        items(ThizSection.entries) { section ->
            Card(
                onClick = { onSelectSection(section) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.testTag("launcher_${section.route}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(sectionIcon(section), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        if (section == ThizSection.APPROVALS && pendingApprovals > 0) {
                            StatusBadge("$pendingApprovals pending", ThizAmber)
                        } else if (section == ThizSection.CUSTOMER_INBOX && unreadInbox > 0) {
                            StatusBadge("$unreadInbox unread", ThizCyan)
                        }
                    }
                    Text(section.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
