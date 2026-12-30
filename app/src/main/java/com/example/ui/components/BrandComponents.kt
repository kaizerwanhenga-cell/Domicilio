package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.BeautyCategory
import com.example.ui.theme.*

/**
 * Resolves drawable:* keys to bundled resources and URIs/URLs asynchronously via Coil ImageRequest.
 * Avoids synchronous main-thread painterResource() decoding of large JPEGs during first-frame sync.
 */
@Composable
fun BundleImage(
    source: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallbackRes: Int = R.drawable.img_hero_salon
) {
    val context = LocalContext.current
    val model: Any = androidx.compose.runtime.remember(source, fallbackRes) {
        when {
            source == "drawable:img_onboarding_beauty" -> R.drawable.img_onboarding_beauty
            source == "drawable:img_hero_salon" -> R.drawable.img_hero_salon
            source == "drawable:img_work_manicure" -> R.drawable.img_work_manicure
            source == "drawable:img_work_hair" -> R.drawable.img_work_hair
            source == "drawable:img_launcher_tg" || source == "drawable:ic_beleza_domicilio" -> R.drawable.ic_beleza_domicilio
            source.startsWith("data:image/") -> {
                val base64Part = source.substringAfter("base64,", missingDelimiterValue = "")
                if (base64Part.isNotEmpty()) {
                    runCatching { android.util.Base64.decode(base64Part, android.util.Base64.DEFAULT) }
                        .getOrNull() ?: fallbackRes
                } else {
                    fallbackRes
                }
            }
            source.isBlank() -> fallbackRes
            else -> source
        }
    }
    if (LocalInspectionMode.current) {
        val previewRes = if (model is Int) model else fallbackRes
        AsyncImage(
            model = previewRes,
            contentDescription = contentDescription,
            placeholder = painterResource(previewRes),
            contentScale = contentScale,
            modifier = modifier
        )
        return
    }
    val request = androidx.compose.runtime.remember(context, model, fallbackRes) {
        ImageRequest.Builder(context)
            .data(model)
            .error(fallbackRes)
            .fallback(fallbackRes)
            .crossfade(false)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun TeuGostoBrandMark(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape((size.value * 0.26f).dp))
            .background(Color(0xFF6E1728))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape((size.value * 0.26f).dp)),
        contentAlignment = Alignment.Center
    ) {
        BundleImage(
            source = "drawable:ic_beleza_domicilio",
            contentDescription = "Beleza Domicílio",
            fallbackRes = R.drawable.ic_beleza_domicilio,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun TeuGostoWordmark(
    markSize: Dp = 30.dp,
    fontSize: Float = 19f,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TeuGostoBrandMark(size = markSize)
        Text(
            text = "Beleza Domicílio",
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = fontSize.sp,
                lineHeight = (fontSize * 1.15f).sp
            ),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CompactTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    val feedback = LocalAppFeedback.current
                    IconButton(
                        onClick = {
                            feedback.tap()
                            onBack()
                        },
                        modifier = Modifier.testTag("top_bar_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Voltar",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                actions()
            }
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    testTag: String = "primary_button",
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    val feedback = LocalAppFeedback.current
    Button(
        onClick = {
            feedback.tap()
            onClick()
        },
        enabled = enabled && !loading,
        shape = RoundedCornerShape(14.dp),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 3.dp,
            pressedElevation = 1.dp,
            disabledElevation = 0.dp
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.42f),
            disabledContentColor = contentColor.copy(alpha = 0.85f)
        ),
        contentPadding = PaddingValues(horizontal = 18.dp),
        modifier = modifier
            .height(52.dp)
            .testTag(testTag)
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = contentColor,
                strokeWidth = 2.2.dp,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTag: String = "secondary_button"
) {
    val feedback = LocalAppFeedback.current
    val isDark = LocalDarkTheme.current
    OutlinedButton(
        onClick = {
            feedback.tap()
            onClick()
        },
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.4.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.70f else 0.52f)
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.48f else 0.58f),
            contentColor = if (isDark) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
        ),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = modifier
            .height(50.dp)
            .testTag(testTag)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Official 4-color Google "G" emblem rendered cleanly via Compose Canvas.
 */
@Composable
fun GoogleLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    val googleBlue = Color(0xFF4285F4)
    val googleRed = Color(0xFFEA4335)
    val googleYellow = Color(0xFFFBBC05)
    val googleGreen = Color(0xFF34A853)

    Canvas(modifier = modifier.size(size)) {
        val diameter = this.size.minDimension
        val stroke = diameter * 0.205f
        val radius = (diameter - stroke) / 2f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val arcTopLeft = Offset(cx - radius, cy - radius)
        val arcSize = Size(radius * 2f, radius * 2f)

        val outerClip = Path().apply {
            addOval(Rect(Offset(cx - diameter / 2f, cy - diameter / 2f), Size(diameter, diameter)))
        }

        clipPath(outerClip) {
            // Red top arc
            drawArc(
                color = googleRed,
                startAngle = -144f,
                sweepAngle = 102f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt)
            )
            // Yellow left arc
            drawArc(
                color = googleYellow,
                startAngle = 140f,
                sweepAngle = 78f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt)
            )
            // Green bottom arc
            drawArc(
                color = googleGreen,
                startAngle = 38f,
                sweepAngle = 104f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt)
            )
            // Blue lower-right arc
            drawArc(
                color = googleBlue,
                startAngle = -10f,
                sweepAngle = 52f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt)
            )
            // Blue crossbar of the "G"
            drawRect(
                color = googleBlue,
                topLeft = Offset(cx - 1f, cy - stroke / 2f),
                size = Size(diameter / 2f + 1f, stroke)
            )
        }
    }
}

/**
 * Commercial-grade Google Sign-In button featuring the official 4-color Google mark.
 */
@Composable
fun GoogleSignInButton(
    text: String = "Entrar com Google",
    loading: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "google_sign_in_button"
) {
    val feedback = LocalAppFeedback.current
    val googleBorder = Color(0xFFDADCE0)
    val googleText = Color(0xFF1F1F1F)
    val googleBlue = Color(0xFF4285F4)

    Surface(
        onClick = {
            if (enabled && !loading) {
                feedback.tap()
                onClick()
            }
        },
        enabled = enabled && !loading,
        shape = RoundedCornerShape(12.dp),
        color = TgWhite,
        border = BorderStroke(1.2.dp, googleBorder),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    color = googleBlue,
                    strokeWidth = 2.2.dp,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "A ligar...",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = googleText,
                    maxLines = 1
                )
            } else {
                GoogleLogoMark(size = 22.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    ),
                    color = googleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun TgTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    leadingIcon: ImageVector? = null,
    isError: Boolean = false,
    supportingText: String? = null,
    testTag: String = "tg_text_field"
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholder.isNotBlank()) ({ Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant) }) else null,
        singleLine = singleLine,
        minLines = minLines,
        isError = isError,
        leadingIcon = leadingIcon?.let {
            { Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp)) }
        },
        supportingText = supportingText?.let { { Text(it) } },
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
fun ProfileAvatar(
    photoUrl: String,
    name: String,
    size: Dp = 44.dp,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    modifier: Modifier = Modifier
) {
    if (photoUrl.isNotBlank()) {
        BundleImage(
            source = photoUrl,
            contentDescription = "Fotografia de $name",
            fallbackRes = R.drawable.img_onboarding_beauty,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(1.dp, borderColor, CircleShape)
        )
    } else {
        val initials = name.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "BD" }
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .border(1.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = (size.value * 0.34f).sp,
                    color = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Composable
fun CategoryIconTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val feedback = LocalAppFeedback.current
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                feedback.tap()
                onClick()
            }
            .padding(vertical = 4.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                .border(
                    width = if (selected) 1.5.dp else 1.2.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) TgWhite else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun categoryIcon(category: BeautyCategory): ImageVector = when (category) {
    BeautyCategory.MANICURE -> Icons.Outlined.AutoAwesome
    BeautyCategory.PEDICURE -> Icons.Outlined.Spa
    BeautyCategory.BARBEARIA -> Icons.Outlined.ContentCut
    BeautyCategory.CABELEIREIRA -> Icons.Outlined.FaceRetouchingNatural
}

@Composable
fun CategoryFilterChips(
    selected: BeautyCategory?,
    includeAll: Boolean = true,
    onSelect: (BeautyCategory?) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (includeAll) {
            item {
                TgFilterChip(
                    label = "Todos",
                    selected = selected == null,
                    onClick = { onSelect(null) }
                )
            }
        }
        items(BeautyCategory.entries) { cat ->
            TgFilterChip(
                label = cat.label,
                selected = selected == cat,
                onClick = { onSelect(cat) }
            )
        }
    }
}

@Composable
fun TgFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val feedback = LocalAppFeedback.current
    FilterChip(
        selected = selected,
        onClick = {
            feedback.tap()
            onClick()
        },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                maxLines = 1
            )
        },
        shape = RoundedCornerShape(12.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = TgWhite,
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurface
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outline,
            borderWidth = 1.2.dp,
            selectedBorderColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier.heightIn(min = 48.dp)
    )
}

@Composable
fun RatingDisplay(
    rating: Double,
    count: Long? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = "Avaliação",
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = if (rating > 0.0) String.format("%.1f", rating) else "Novo",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        if (count != null && count > 0) {
            Text(
                text = "($count)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(backgroundColor)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
fun DemoBadge(modifier: Modifier = Modifier) {
    StatusPill(
        label = "Demonstração",
        backgroundColor = TgGoldSoft,
        contentColor = TgGold,
        modifier = modifier
    )
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (!actionText.isNullOrBlank() && onAction != null) {
            Spacer(Modifier.height(4.dp))
            PrimaryButton(
                text = actionText,
                onClick = onAction,
                testTag = "empty_state_action"
            )
        }
    }
}

@Composable
fun ErrorStateView(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    EmptyStateView(
        icon = Icons.Outlined.WifiOff,
        title = "Não foi possível carregar os dados",
        subtitle = message,
        actionText = if (onRetry != null) "Tentar novamente" else null,
        onAction = onRetry,
        modifier = modifier
    )
}

@Composable
fun LoadingView(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 2.5.dp)
    }
}
