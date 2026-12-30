package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    postsState: UiState<List<WorkPost>>,
    prosState: UiState<List<ProfessionalProfile>>,
    myLikes: Set<String>,
    mySaved: Set<String>,
    myFollowing: Set<String>,
    myBlocked: Set<String>,
    unreadNotifications: Int,
    currentUserId: String,
    repository: TeuGostoRepository,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: (ProfessionalProfile) -> Unit,
    onBookFromPost: (WorkPost) -> Unit,
    onLike: (WorkPost, Boolean) -> Unit,
    onSave: (WorkPost, Boolean) -> Unit,
    onFollow: (String, Boolean, Long) -> Unit,
    onAddComment: (WorkPost, String, String) -> Unit,
    onDeleteComment: (String, String) -> Unit,
    onReportPost: (String, String) -> Unit,
    onBlockUser: (String) -> Unit,
    onOpenPublish: (() -> Unit)? = null
) {
    var activeFeedTab by remember { mutableIntStateOf(0) } // 0 = Explorar, 1 = Seguindo
    var selectedCategory by remember { mutableStateOf<BeautyCategory?>(null) }
    var commentsPost by remember { mutableStateOf<WorkPost?>(null) }
    var reportPostId by remember { mutableStateOf<String?>(null) }
    var reportReason by remember { mutableStateOf("") }

    val realPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val realPros = (prosState as? UiState.Success)?.data.orEmpty()

    val effectivePosts = remember(realPosts, myBlocked, activeFeedTab, selectedCategory, myFollowing) {
        realPosts
            .filter { it.authorId !in myBlocked }
            .filter { selectedCategory == null || BeautyCategory.fromKey(it.category) == selectedCategory }
            .filter { activeFeedTab == 0 || it.authorId in myFollowing }
    }

    val effectivePros = remember(realPros, myBlocked, selectedCategory) {
        realPros
            .filter { it.ownerId !in myBlocked }
            .filter { selectedCategory == null || it.categories.any { c -> BeautyCategory.fromKey(c) == selectedCategory } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Brand top bar
        Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TeuGostoWordmark(
                        markSize = 30.dp,
                        fontSize = 18.5f,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.weight(1f))
                    val feedback = LocalAppFeedback.current
                    IconButton(
                        onClick = {
                            feedback.tap()
                            onOpenSearch()
                        },
                        modifier = Modifier.testTag("feed_search_button")
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = "Pesquisar", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    IconButton(
                        onClick = {
                            feedback.tap()
                            onOpenNotifications()
                        },
                        modifier = Modifier.testTag("feed_notifications_button")
                    ) {
                        Box {
                            Icon(Icons.Outlined.Notifications, contentDescription = "Notificações", tint = MaterialTheme.colorScheme.onSurface)
                            if (unreadNotifications > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .align(Alignment.TopEnd)
                                        .offset(x = 4.dp, y = (-4).dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (unreadNotifications > 9) "9+" else "$unreadNotifications",
                                        fontSize = 9.sp,
                                        color = TgWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Explorar / Seguindo tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    FeedTabItem("Explorar", activeFeedTab == 0) { activeFeedTab = 0 }
                    FeedTabItem("Seguindo", activeFeedTab == 1) { activeFeedTab = 1 }
                }
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 104.dp)
        ) {
            // Search prompt pill
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .heightIn(min = 48.dp)
                        .clickable { onOpenSearch() }
                        .testTag("home_search_bar")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Pesquisar profissionais ou serviços...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Animated right-to-left Hero Carousel on home screen
            if (activeFeedTab == 0 && selectedCategory == null) {
                item {
                    HeroBannerCarousel(onBannerClick = onOpenSearch)
                    Spacer(Modifier.height(16.dp))
                }
            }

            // 4 Official Category icon tiles
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BeautyCategory.entries.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        CategoryIconTile(
                            label = cat.label,
                            icon = categoryIcon(cat),
                            selected = isSelected,
                            onClick = { selectedCategory = if (isSelected) null else cat },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // Featured studios horizontal strip
            if (activeFeedTab == 0 && effectivePros.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Profissionais em destaque",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(
                            onClick = onOpenSearch,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Ver todos", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(effectivePros.take(8), key = { it.id }) { pro ->
                            FeaturedProCard(
                                pro = pro,
                                onClick = { onOpenProfile(pro) }
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }

            when (postsState) {
                is UiState.Loading -> {
                    item { LoadingView() }
                }
                is UiState.Error -> {
                    item { ErrorStateView(message = postsState.message) }
                }
                is UiState.Success -> {
                    if (effectivePosts.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = if (activeFeedTab == 1) Icons.Outlined.PeopleOutline else Icons.Outlined.PhotoLibrary,
                                title = if (activeFeedTab == 1) "Ainda não segues profissionais" else "Ainda não existem publicações",
                                subtitle = if (activeFeedTab == 1) {
                                    "Segue profissionais no separador Explorar para acompanhar os novos trabalhos."
                                } else {
                                    "Quando profissionais publicarem trabalhos nesta categoria, aparecerão aqui."
                                },
                                actionText = when {
                                    activeFeedTab == 1 -> "Explorar"
                                    onOpenPublish != null -> "Publicar trabalho"
                                    else -> null
                                },
                                onAction = if (activeFeedTab == 1) ({ activeFeedTab = 0 }) else onOpenPublish
                            )
                        }
                    } else {
                        items(effectivePosts, key = { it.id }) { post ->
                            val matchingPro = effectivePros.firstOrNull { it.ownerId == post.authorId }
                            val isLiked = post.id in myLikes
                            val isSaved = post.id in mySaved
                            WorkPostCard(
                                post = post,
                                liked = isLiked,
                                saved = isSaved,
                                following = post.authorId in myFollowing,
                                isOwnPost = post.authorId == currentUserId,
                                onAuthorClick = { matchingPro?.let(onOpenProfile) },
                                onLikeClick = { onLike(post, isLiked) },
                                onCommentClick = { commentsPost = post },
                                onSaveClick = { onSave(post, isSaved) },
                                onFollowClick = {
                                    onFollow(post.authorId, post.authorId in myFollowing, matchingPro?.followerCount ?: 0L)
                                },
                                onBookClick = { onBookFromPost(post) },
                                onReportClick = { reportPostId = post.id },
                                onBlockClick = { onBlockUser(post.authorId) }
                            )
                            HorizontalDivider(thickness = 6.dp, color = MaterialTheme.colorScheme.surfaceVariant)
                        }
                    }
                }
            }
        }
    }

    commentsPost?.let { post ->
        CommentsBottomSheet(
            post = post,
            currentUserId = currentUserId,
            repository = repository,
            onDismiss = { commentsPost = null },
            onAddComment = { text, replyTo -> onAddComment(post, text, replyTo) },
            onDeleteComment = { commentId -> onDeleteComment(post.id, commentId) }
        )
    }

    reportPostId?.let { pid ->
        AlertDialog(
            onDismissRequest = { reportPostId = null; reportReason = "" },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Denunciar publicação") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Indica brevemente o motivo da denúncia:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TgTextField(
                        value = reportReason,
                        onValueChange = { reportReason = it },
                        label = "Motivo",
                        singleLine = false,
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = reportReason.trim().length >= 3,
                    onClick = {
                        onReportPost(pid, reportReason)
                        reportPostId = null
                        reportReason = ""
                    }
                ) { Text("Enviar", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { reportPostId = null; reportReason = "" }) {
                    Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun FeedTabItem(label: String, selected: Boolean, onClick: () -> Unit) {
    val feedback = LocalAppFeedback.current
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable {
                feedback.tap()
                onClick()
            }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
        )
    }
}

private data class HeroSlide(
    val imageKey: String,
    val title: String,
    val subtitle: String
)

@Composable
private fun HeroBannerCarousel(
    onBannerClick: () -> Unit
) {
    val slides = remember {
        listOf(
            HeroSlide(
                imageKey = "drawable:img_hero_salon",
                title = "Beleza\nao domicílio",
                subtitle = "Profissionais de confiança até à tua porta"
            ),
            HeroSlide(
                imageKey = "drawable:img_work_manicure",
                title = "Manicure\n& Pedicure",
                subtitle = "Acabamento impecável no conforto de casa"
            ),
            HeroSlide(
                imageKey = "drawable:img_work_hair",
                title = "Cabeleireira\n& Barbearia",
                subtitle = "Trabalhos reais — agenda já o teu horário"
            )
        )
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { slides.size })

    LaunchedEffect(pagerState.settledPage, pagerState.isScrollInProgress) {
        if (!pagerState.isScrollInProgress) {
            delay(4000L)
            val nextPage = (pagerState.currentPage + 1) % slides.size
            pagerState.animateScrollToPage(
                page = nextPage,
                animationSpec = tween(durationMillis = 650)
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(142.dp)
            .clip(RoundedCornerShape(14.dp))
            .testTag("home_hero_carousel")
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            val slide = slides[pageIndex]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onBannerClick)
            ) {
                BundleImage(
                    source = slide.imageKey,
                    contentDescription = slide.title.replace("\n", " "),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    TgBurgundyDark.copy(alpha = 0.90f),
                                    TgBurgundy.copy(alpha = 0.52f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 18.dp, end = 92.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 24.sp
                        ),
                        color = TgWhite
                    )
                    Text(
                        text = slide.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TgWhite.copy(alpha = 0.92f),
                        maxLines = 2
                    )
                }
            }
        }

        // Animated indicator dots
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(slides.size) { idx ->
                val isCurrent = pagerState.currentPage == idx
                val dotWidth by animateDpAsState(
                    targetValue = if (isCurrent) 20.dp else 6.dp,
                    animationSpec = tween(durationMillis = 300),
                    label = "hero_dot_width"
                )
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(if (isCurrent) TgWhite else TgWhite.copy(alpha = 0.48f))
                )
            }
        }
    }
}

@Composable
private fun FeaturedProCard(
    pro: ProfessionalProfile,
    onClick: () -> Unit
) {
    val feedback = LocalAppFeedback.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .width(248.dp)
            .clickable {
                feedback.tap()
                onClick()
            }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProfileAvatar(photoUrl = pro.photoUrl, name = pro.businessName, size = 56.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = pro.businessName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                RatingDisplay(rating = pro.ratingAvg, count = pro.ratingCount)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Outlined.LocationOn, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                    Text(
                        text = pro.municipality.ifBlank { pro.province },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (pro.premiumActive) StatusPill("Premium", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

@Composable
fun WorkPostCard(
    post: WorkPost,
    liked: Boolean,
    saved: Boolean,
    following: Boolean,
    isOwnPost: Boolean,
    onAuthorClick: () -> Unit,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onSaveClick: () -> Unit,
    onFollowClick: () -> Unit,
    onBookClick: () -> Unit,
    onReportClick: () -> Unit,
    onBlockClick: () -> Unit
) {
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(vertical = 12.dp)
    ) {
        // Post Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProfileAvatar(
                photoUrl = post.authorPhotoUrl,
                name = post.businessName,
                size = 40.dp,
                modifier = Modifier.clickable(onClick = onAuthorClick)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onAuthorClick)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = post.businessName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (post.sponsored) StatusPill("Patrocinado", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary)
                }
                Text(
                    text = post.locationLabel.ifBlank { BeautyCategory.fromKey(post.category).label },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!isOwnPost) {
                OutlinedButton(
                    onClick = onFollowClick,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (following) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (following) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer,
                        contentColor = if (following) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (following) "A seguir" else "Seguir", style = MaterialTheme.typography.labelMedium)
                }
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "Mais opções", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Ver perfil") },
                        onClick = { menuExpanded = false; onAuthorClick() }
                    )
                    if (!isOwnPost) {
                        DropdownMenuItem(
                            text = { Text("Denunciar publicação") },
                            onClick = { menuExpanded = false; onReportClick() }
                        )
                        DropdownMenuItem(
                            text = { Text("Bloquear utilizador", color = TgError) },
                            onClick = { menuExpanded = false; onBlockClick() }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Main photo (clean, prominent, real photography)
        val firstImage = post.imageUrls.firstOrNull().orEmpty()
        BundleImage(
            source = firstImage,
            contentDescription = post.caption,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
        )

        // Action icons row
        val feedback = LocalAppFeedback.current
        val heartScale by animateFloatAsState(
            targetValue = if (liked) 1.18f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "heart_scale"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (!liked) feedback.like() else feedback.tap()
                onLikeClick()
            }) {
                Icon(
                    imageVector = if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Gostar",
                    tint = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.scale(heartScale)
                )
            }
            Text("${post.likeCount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = {
                feedback.tap()
                onCommentClick()
            }) {
                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Comentar", tint = MaterialTheme.colorScheme.onSurface)
            }
            Text("${post.commentCount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = {
                feedback.tap()
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "${post.businessName} no Beleza Domicílio: ${post.caption}"
                    )
                }
                context.startActivity(Intent.createChooser(share, "Partilhar trabalho"))
            }) {
                Icon(Icons.Outlined.Share, contentDescription = "Partilhar", tint = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = {
                if (!saved) feedback.like() else feedback.tap()
                onSaveClick()
            }) {
                Icon(
                    imageVector = if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "Guardar",
                    tint = if (saved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Caption, linked service & price in Kz
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = post.caption,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatusPill(
                    label = post.serviceName.ifBlank { BeautyCategory.fromKey(post.category).label },
                    backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
                if (post.priceKz > 0L) {
                    Text(
                        text = KzFormatter.format(post.priceKz),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            PrimaryButton(
                text = if (post.serviceId.isNotBlank()) "Marcar serviço" else "Ver perfil profissional",
                onClick = if (post.serviceId.isNotBlank()) onBookClick else onAuthorClick,
                testTag = "post_book_button_${post.id}",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsBottomSheet(
    post: WorkPost,
    currentUserId: String,
    repository: TeuGostoRepository,
    onDismiss: () -> Unit,
    onAddComment: (text: String, replyToId: String) -> Unit,
    onDeleteComment: (String) -> Unit
) {
    val feedback = LocalAppFeedback.current
    val commentsFlow = remember(post.id) {
        repository.observeComments(post.id).catch { emit(emptyList()) }
    }
    val comments by commentsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var commentText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<PostComment?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Comentários (${comments.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            if (comments.isEmpty()) {
                Text(
                    text = "Ainda não existem comentários. Sê o primeiro a comentar!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(comments, key = { it.id }) { c ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProfileAvatar(c.authorPhotoUrl, c.authorName, size = 32.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.authorName, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
                                Text(c.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "Responder",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable { replyTarget = c }
                                            .padding(vertical = 4.dp)
                                    )
                                    if (c.authorId == currentUserId) {
                                        Text(
                                            text = "Eliminar",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TgError,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable { onDeleteComment(c.id) }
                                                .padding(vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            replyTarget?.let { target ->
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "A responder a ${target.authorName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { replyTarget = null }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Cancelar resposta", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TgTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    label = "Escreve um comentário...",
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    enabled = commentText.isNotBlank(),
                    onClick = {
                        feedback.tap()
                        onAddComment(commentText.trim(), replyTarget?.id.orEmpty())
                        commentText = ""
                        replyTarget = null
                    },
                    modifier = Modifier.testTag("comment_send_button")
                ) {
                    Icon(
                        Icons.Outlined.Send,
                        contentDescription = "Enviar comentário",
                        tint = if (commentText.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    )
                }
            }
        }
    }
}
