package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun SavedPostsScreen(
    postsState: UiState<List<WorkPost>>,
    savedIds: Set<String>,
    onBack: (() -> Unit)? = null,
    onUnsave: (WorkPost) -> Unit,
    onBookFromPost: (WorkPost) -> Unit
) {
    if (onBack != null) BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        CompactTopBar(title = "Guardados", onBack = onBack)
        when (postsState) {
            is UiState.Loading -> LoadingView()
            is UiState.Error -> ErrorStateView(postsState.message)
            is UiState.Success -> {
                val savedPosts = postsState.data.filter { it.id in savedIds }
                if (savedPosts.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.BookmarkBorder,
                        title = "Ainda não guardaste trabalhos",
                        subtitle = "Toca no ícone de marcador nas publicações para rever inspirações mais tarde."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(savedPosts, key = { it.id }) { post ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    BundleImage(
                                        source = post.imageUrls.firstOrNull().orEmpty(),
                                        contentDescription = post.caption,
                                        modifier = Modifier
                                            .size(80.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(post.businessName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(post.caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        if (post.priceKz > 0L) {
                                            Text(KzFormatter.format(post.priceKz), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.secondary)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(
                                                onClick = { onBookFromPost(post) },
                                                contentPadding = PaddingValues(horizontal = 4.dp),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Marcar", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                                            }
                                            TextButton(
                                                onClick = { onUnsave(post) },
                                                contentPadding = PaddingValues(horizontal = 4.dp),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Remover", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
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
}

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onBack: (() -> Unit)? = null,
    onMarkRead: (String) -> Unit
) {
    if (onBack != null) BackHandler(onBack = onBack)
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Todas, 1=Marcações, 2=Interações

    val filtered = remember(notifications, selectedTab) {
        when (selectedTab) {
            1 -> notifications.filter { it.type.startsWith("booking") || it.type == "reminder" }
            2 -> notifications.filter { it.type in setOf("follower", "comment", "like") }
            else -> notifications
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        CompactTopBar(title = "Notificações", onBack = onBack)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            listOf("Todas", "Marcações", "Interações").forEachIndexed { idx, label ->
                Column(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { selectedTab = idx }
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (selectedTab == idx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(2.5.dp)
                            .background(if (selectedTab == idx) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent)
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        if (filtered.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.NotificationsNone,
                title = "Sem notificações",
                subtitle = "Vais receber alertas sobre marcações, seguidores, comentários e pagamentos aqui."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 104.dp)
            ) {
                items(filtered, key = { it.id }) { n ->
                    val (icon, bg, fg) = when (n.type) {
                        "booking_confirmed" -> Triple(Icons.Outlined.CheckCircle, TgSuccessSoft, TgSuccess)
                        "booking_refused", "booking_cancelled" -> Triple(Icons.Outlined.Cancel, TgErrorSoft, TgError)
                        "booking_new", "reminder" -> Triple(Icons.Outlined.CalendarMonth, TgInfoSoft, TgInfo)
                        "like" -> Triple(Icons.Outlined.Favorite, TgBurgundySoft, TgBurgundy)
                        "follower" -> Triple(Icons.Outlined.PersonAdd, TgBurgundySoft, TgBurgundy)
                        "comment" -> Triple(Icons.Outlined.ChatBubbleOutline, TgInfoSoft, TgInfo)
                        else -> Triple(Icons.Outlined.Payments, TgGoldSoft, TgGold)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (!n.read) onMarkRead(n.id) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(bg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                n.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (!n.read) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!n.read) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(start = 72.dp))
                }
            }
        }
    }
}
