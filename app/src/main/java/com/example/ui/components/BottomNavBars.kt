package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*

enum class ClientTab(
    val contentDesc: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Início", Icons.Filled.Home, Icons.Outlined.Home),
    EXPLORE("Explorar", Icons.Filled.Search, Icons.Outlined.Search),
    SAVED("Guardados", Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder),
    BOOKINGS("Marcações", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    PROFILE("Perfil", Icons.Filled.AccountCircle, Icons.Outlined.AccountCircle)
}

enum class ProTab(
    val contentDesc: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("Painel", Icons.Filled.Home, Icons.Outlined.Home),
    BOOKINGS("Marcações", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    PUBLISH("Publicar", Icons.Filled.Add, Icons.Outlined.Add),
    ACTIVITY("Atividade", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
    PROFILE("Perfil", Icons.Filled.AccountCircle, Icons.Outlined.AccountCircle)
}

/**
 * Floating frosted-glass capsule bottom navigation bar with a separated circular action button
 * on the right (Search/Explore for clients, "+" Publish for professionals).
 */
@Composable
fun ClientBottomNavBar(
    selectedTab: ClientTab,
    userPhotoUrl: String = "",
    userName: String = "",
    unreadCount: Int = 0,
    onSelect: (ClientTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalDarkTheme.current
    val glassFill = if (isDark) TgGlassDarkFill else TgGlassLightFill
    val glassBorderBrush = remember(isDark) {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(TgGlassDarkBorderTop, TgGlassDarkBorderBottom)
            } else {
                listOf(TgGlassLightBorderTop, TgGlassLightBorderBottom)
            }
        )
    }

    val mainTabs = remember {
        listOf(ClientTab.HOME, ClientTab.SAVED, ClientTab.BOOKINGS, ClientTab.PROFILE)
    }
    val exploreSelected = selectedTab == ClientTab.EXPLORE

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Main frosted glass capsule pill
        Row(
            modifier = Modifier
                .weight(1f)
                .height(62.dp)
                .shadow(
                    elevation = if (isDark) 14.dp else 10.dp,
                    shape = RoundedCornerShape(31.dp),
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.50f else 0.16f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.18f)
                )
                .clip(RoundedCornerShape(31.dp))
                .background(glassFill)
                .border(1.2.dp, glassBorderBrush, RoundedCornerShape(31.dp))
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            mainTabs.forEach { tab ->
                val selected = tab == selectedTab
                if (tab == ClientTab.PROFILE) {
                    GlassAvatarNavItem(
                        photoUrl = userPhotoUrl,
                        userName = userName,
                        selected = selected,
                        contentDesc = tab.contentDesc,
                        onClick = { onSelect(tab) },
                        testTag = "nav_client_profile",
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    GlassPillNavItem(
                        icon = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDesc = tab.contentDesc,
                        selected = selected,
                        showDot = tab == ClientTab.BOOKINGS && unreadCount > 0,
                        onClick = { onSelect(tab) },
                        testTag = "nav_client_${tab.name.lowercase()}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Separated floating circular Search button on the right
        FloatingGlassCircleAction(
            icon = if (exploreSelected) Icons.Filled.Search else Icons.Outlined.Search,
            contentDesc = ClientTab.EXPLORE.contentDesc,
            highlighted = exploreSelected,
            accentFilled = false,
            onClick = { onSelect(ClientTab.EXPLORE) },
            testTag = "nav_client_explore"
        )
    }
}

@Composable
fun ProBottomNavBar(
    selectedTab: ProTab,
    userPhotoUrl: String = "",
    userName: String = "",
    unreadCount: Int,
    onSelect: (ProTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalDarkTheme.current
    val glassFill = if (isDark) TgGlassDarkFill else TgGlassLightFill
    val glassBorderBrush = remember(isDark) {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(TgGlassDarkBorderTop, TgGlassDarkBorderBottom)
            } else {
                listOf(TgGlassLightBorderTop, TgGlassLightBorderBottom)
            }
        )
    }

    val mainTabs = remember {
        listOf(ProTab.DASHBOARD, ProTab.BOOKINGS, ProTab.ACTIVITY, ProTab.PROFILE)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Main frosted glass capsule pill
        Row(
            modifier = Modifier
                .weight(1f)
                .height(62.dp)
                .shadow(
                    elevation = if (isDark) 14.dp else 10.dp,
                    shape = RoundedCornerShape(31.dp),
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.50f else 0.16f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.18f)
                )
                .clip(RoundedCornerShape(31.dp))
                .background(glassFill)
                .border(1.2.dp, glassBorderBrush, RoundedCornerShape(31.dp))
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            mainTabs.forEach { tab ->
                val selected = tab == selectedTab
                if (tab == ProTab.PROFILE) {
                    GlassAvatarNavItem(
                        photoUrl = userPhotoUrl,
                        userName = userName,
                        selected = selected,
                        contentDesc = tab.contentDesc,
                        onClick = { onSelect(tab) },
                        testTag = "nav_pro_profile",
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    GlassPillNavItem(
                        icon = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDesc = tab.contentDesc,
                        selected = selected,
                        showDot = tab == ProTab.ACTIVITY && unreadCount > 0,
                        onClick = { onSelect(tab) },
                        testTag = "nav_pro_${tab.name.lowercase()}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Separated floating burgundy circular "+" publish button exclusively for professionals
        FloatingGlassCircleAction(
            icon = Icons.Filled.Add,
            contentDesc = ProTab.PUBLISH.contentDesc,
            highlighted = false,
            accentFilled = true,
            onClick = { onSelect(ProTab.PUBLISH) },
            testTag = "nav_pro_publish"
        )
    }
}

@Composable
private fun FloatingGlassCircleAction(
    icon: ImageVector,
    contentDesc: String,
    highlighted: Boolean,
    accentFilled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val isDark = LocalDarkTheme.current
    val feedback = LocalAppFeedback.current
    val fillColor by animateColorAsState(
        targetValue = when {
            accentFilled || highlighted -> MaterialTheme.colorScheme.primary
            isDark -> TgGlassDarkFill
            else -> TgGlassLightFill
        },
        animationSpec = tween(220),
        label = "glass_circle_fill"
    )
    val iconTint by animateColorAsState(
        targetValue = if (accentFilled || highlighted) TgWhite else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(220),
        label = "glass_circle_icon"
    )
    val borderBrush = remember(isDark, accentFilled, highlighted) {
        if (accentFilled || highlighted) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.42f),
                    Color.Black.copy(alpha = 0.14f)
                )
            )
        } else {
            Brush.verticalGradient(
                if (isDark) listOf(TgGlassDarkBorderTop, TgGlassDarkBorderBottom)
                else listOf(TgGlassLightBorderTop, TgGlassLightBorderBottom)
            )
        }
    }

    Box(
        modifier = Modifier
            .size(62.dp)
            .shadow(
                elevation = if (isDark) 14.dp else 10.dp,
                shape = CircleShape,
                ambientColor = if (accentFilled || highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                else Color.Black.copy(alpha = if (isDark) 0.50f else 0.16f),
                spotColor = if (accentFilled || highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                else Color.Black.copy(alpha = if (isDark) 0.55f else 0.18f)
            )
            .clip(CircleShape)
            .background(fillColor)
            .border(1.2.dp, borderBrush, CircleShape)
            .clickable {
                feedback.tap()
                onClick()
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = iconTint,
            modifier = Modifier.size(if (accentFilled) 28.dp else 25.dp)
        )
    }
}

@Composable
private fun GlassPillNavItem(
    icon: ImageVector,
    contentDesc: String,
    selected: Boolean,
    showDot: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalDarkTheme.current
    val feedback = LocalAppFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    val pillColor by animateColorAsState(
        targetValue = when {
            selected && isDark -> MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
            selected && !isDark -> MaterialTheme.colorScheme.primaryContainer
            else -> Color.Transparent
        },
        animationSpec = tween(220),
        label = "glass_nav_pill"
    )
    val tint by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f),
        animationSpec = tween(220),
        label = "glass_nav_tint"
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(26.dp))
            .background(pillColor)
            .then(
                if (selected) Modifier.border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.45f else 0.25f),
                    shape = RoundedCornerShape(26.dp)
                ) else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                feedback.tap()
                onClick()
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = tint,
                modifier = Modifier.size(25.dp)
            )
            if (showDot) {
                Box(
                    modifier = Modifier
                        .offset(x = 3.dp, y = (-2).dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .border(1.2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun GlassAvatarNavItem(
    photoUrl: String,
    userName: String,
    selected: Boolean,
    contentDesc: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalDarkTheme.current
    val feedback = LocalAppFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    val pillColor by animateColorAsState(
        targetValue = when {
            selected && isDark -> MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
            selected && !isDark -> MaterialTheme.colorScheme.primaryContainer
            else -> Color.Transparent
        },
        animationSpec = tween(220),
        label = "glass_avatar_pill"
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(26.dp))
            .background(pillColor)
            .then(
                if (selected) Modifier.border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.45f else 0.25f),
                    shape = RoundedCornerShape(26.dp)
                ) else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                feedback.tap()
                onClick()
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        if (photoUrl.isNotBlank()) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (selected) 2.dp else 1.2.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    )
                    .padding(if (selected) 2.dp else 1.dp),
                contentAlignment = Alignment.Center
            ) {
                ProfileAvatar(
                    photoUrl = photoUrl,
                    name = userName.ifBlank { "Perfil" },
                    size = 28.dp,
                    borderColor = Color.Transparent
                )
            }
        } else {
            Icon(
                imageVector = if (selected) Icons.Filled.AccountCircle else Icons.Outlined.AccountCircle,
                contentDescription = contentDesc,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f),
                modifier = Modifier.size(27.dp)
            )
        }
    }
}
