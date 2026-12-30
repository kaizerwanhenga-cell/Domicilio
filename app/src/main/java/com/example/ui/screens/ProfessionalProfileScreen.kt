package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.flow.catch

@Composable
fun ProfessionalProfileScreen(
    pro: ProfessionalProfile,
    posts: List<WorkPost>,
    services: List<BeautyService>,
    following: Boolean,
    isOwnProfile: Boolean,
    repository: TeuGostoRepository,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onBookService: (BeautyService?) -> Unit,
    onReplyReview: (String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Trabalhos, 1=Serviços, 2=Avaliações, 3=Informações
    var replyingReviewId by remember { mutableStateOf<String?>(null) }
    var replyText by remember { mutableStateOf("") }
    var viewingPost by remember { mutableStateOf<WorkPost?>(null) }

    val reviewsFlow = remember(pro.ownerId) {
        repository.observeProReviews(pro.ownerId).catch { emit(emptyList()) }
    }
    val reviews by reviewsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val proPosts = remember(posts, pro.ownerId) {
        posts.filter { it.authorId == pro.ownerId }
    }
    val proServices = remember(services, pro.ownerId) {
        services.filter { it.ownerId == pro.ownerId && it.active }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Hero cover + overlapping circular avatar matching mockup
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    BundleImage(
                        source = pro.coverUrl.ifBlank { "drawable:img_hero_salon" },
                        contentDescription = "Capa de ${pro.businessName}",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.45f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.3f)
                                    )
                                )
                            )
                    )
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.38f))
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Voltar", tint = TgWhite)
                    }
                    // Overlapping profile avatar
                    ProfileAvatar(
                        photoUrl = pro.photoUrl,
                        name = pro.businessName,
                        size = 88.dp,
                        borderColor = TgWhite,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 42.dp)
                            .border(3.dp, TgWhite, CircleShape)
                    )
                }
                Spacer(Modifier.height(50.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = pro.businessName,
                            style = MaterialTheme.typography.titleLarge,
                            color = TgTextPrimary
                        )
                        if (pro.premiumActive) {
                            Icon(Icons.Filled.Verified, contentDescription = "Premium", tint = TgGold, modifier = Modifier.size(18.dp))
                        }
                    }
                    RatingDisplay(rating = pro.ratingAvg, count = pro.ratingCount)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Outlined.LocationOn, null, tint = TgTextSecondary, modifier = Modifier.size(14.dp))
                        Text(pro.locationDisplay, style = MaterialTheme.typography.bodySmall, color = TgTextSecondary)
                    }
                    if (pro.bio.isNotBlank()) {
                        Text(
                            text = pro.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TgTextPrimary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    // Stats Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileStat("${pro.followerCount}", "Seguidores")
                        ProfileStat("${proPosts.size}", "Publicações")
                        ProfileStat("${proServices.size}", "Serviços")
                    }

                    Spacer(Modifier.height(12.dp))
                    // Action buttons (Seguir burgundy + Marcar Serviço gold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!isOwnProfile) {
                            PrimaryButton(
                                text = if (following) "A seguir" else "Seguir",
                                onClick = onToggleFollow,
                                containerColor = if (following) TgBackgroundAlt else TgBurgundy,
                                contentColor = if (following) TgTextPrimary else TgWhite,
                                modifier = Modifier.weight(1f),
                                testTag = "profile_follow_button"
                            )
                        }
                        PrimaryButton(
                            text = "Marcar Serviço",
                            onClick = { onBookService(proServices.firstOrNull()) },
                            containerColor = TgGold,
                            contentColor = TgWhite,
                            modifier = Modifier.weight(1f),
                            testTag = "profile_book_button"
                        )
                        if (pro.showContact && pro.whatsappNumber.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    val digits = pro.whatsappNumber.filter { it.isDigit() }
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits"))
                                    context.startActivity(intent)
                                },
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, TgBorder, RoundedCornerShape(10.dp))
                            ) {
                                Icon(Icons.Outlined.Chat, contentDescription = "WhatsApp", tint = TgSuccess)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                // 4 Tabs
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    edgePadding = 16.dp
                ) {
                    listOf("Trabalhos", "Serviços", "Avaliações", "Informações").forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = {
                                Text(
                                    label,
                                    color = if (selectedTab == idx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (selectedTab == idx) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        )
                    }
                }
            }

            when (selectedTab) {
                // Trabalhos: 3-column photo grid
                0 -> {
                    if (proPosts.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Outlined.PhotoLibrary,
                                title = "Sem trabalhos publicados",
                                subtitle = "Este profissional ainda não publicou fotografias."
                            )
                        }
                    } else {
                        val rows = proPosts.chunked(3)
                        items(rows) { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp, vertical = 1.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                rowItems.forEach { post ->
                                    BundleImage(
                                        source = post.imageUrls.firstOrNull().orEmpty(),
                                        contentDescription = post.caption,
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clickable { viewingPost = post }
                                    )
                                }
                                repeat(3 - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Serviços
                1 -> {
                    if (proServices.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Outlined.ContentCut,
                                title = "Sem serviços disponíveis",
                                subtitle = "O profissional ainda não adicionou serviços ativos."
                            )
                        }
                    } else {
                        items(proServices, key = { it.id }) { srv ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(srv.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        if (srv.description.isNotBlank()) {
                                            Text(srv.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = KzFormatter.format(srv.priceKz),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Text("${srv.durationMinutes} min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    PrimaryButton(
                                        text = "Marcar",
                                        onClick = { onBookService(srv) },
                                        testTag = "service_book_${srv.id}"
                                    )
                                }
                            }
                        }
                    }
                }

                // Avaliações
                2 -> {
                    if (reviews.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Outlined.StarOutline,
                                title = "Ainda sem avaliações",
                                subtitle = "As avaliações ficam disponíveis apenas após atendimentos concluídos."
                            )
                        }
                    } else {
                        items(reviews, key = { it.id }) { rev ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(rev.clientName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Row {
                                            repeat(5) { idx ->
                                                Icon(
                                                    imageVector = Icons.Filled.Star,
                                                    contentDescription = null,
                                                    tint = if (idx < rev.rating) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (rev.comment.isNotBlank()) {
                                        Text(rev.comment, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    if (rev.proReply.isNotBlank()) {
                                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                text = "Resposta: ${rev.proReply}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    } else if (isOwnProfile) {
                                        TextButton(onClick = { replyingReviewId = rev.id }) {
                                            Text("Responder avaliação", color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Informações
                3 -> {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            InfoRow(Icons.Outlined.Category, "Categorias", pro.categories.joinToString(", ") { BeautyCategory.fromKey(it).label })
                            InfoRow(Icons.Outlined.Storefront, "Modalidade", pro.serviceModeLabel)
                            InfoRow(Icons.Outlined.LocationOn, "Localização", pro.addressLabel.ifBlank { pro.locationDisplay })
                            InfoRow(Icons.Outlined.Schedule, "Horário", "${pro.openTime} - ${pro.closeTime} (${pro.workDays.joinToString(", ")})")
                            if (pro.breakStart.isNotBlank() && pro.breakEnd.isNotBlank()) {
                                InfoRow(Icons.Outlined.Coffee, "Intervalo", "${pro.breakStart} - ${pro.breakEnd}")
                            }
                        }
                    }
                }
            }
        }
    }

    viewingPost?.let { p ->
        AlertDialog(
            onDismissRequest = { viewingPost = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(p.serviceName.ifBlank { BeautyCategory.fromKey(p.category).label }) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BundleImage(
                        source = p.imageUrls.firstOrNull().orEmpty(),
                        contentDescription = p.caption,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Text(p.caption, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    if (p.priceKz > 0L) {
                        Text(KzFormatter.format(p.priceKz), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            },
            confirmButton = {
                if (p.serviceId.isNotBlank()) {
                    TextButton(onClick = {
                        val srv = proServices.firstOrNull { it.id == p.serviceId }
                        viewingPost = null
                        onBookService(srv)
                    }) { Text("Marcar serviço", color = MaterialTheme.colorScheme.primary) }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewingPost = null }) { Text("Fechar", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        )
    }

    replyingReviewId?.let { rid ->
        AlertDialog(
            onDismissRequest = { replyingReviewId = null; replyText = "" },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Responder à avaliação") },
            text = {
                TgTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    label = "A tua resposta",
                    singleLine = false,
                    minLines = 2
                )
            },
            confirmButton = {
                TextButton(
                    enabled = replyText.isNotBlank(),
                    onClick = {
                        onReplyReview(rid, replyText)
                        replyingReviewId = null
                        replyText = ""
                    }
                ) { Text("Publicar", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { replyingReviewId = null; replyText = "" }) {
                    Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun ProfileStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun InfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Column {
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
