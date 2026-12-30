package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutUser
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.TeuGostoTheme
import com.example.ui.theme.TgBurgundy
import com.example.ui.theme.TgWhite
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.util.Calendar

private sealed interface AppSubScreen {
    data class Profile(val pro: ProfessionalProfile) : AppSubScreen
    data class BookingFlow(val pro: ProfessionalProfile, val initialService: BeautyService?) : AppSubScreen
    data object ProfileSaved : AppSubScreen
    data object Notifications : AppSubScreen
    data object ProSetup : AppSubScreen
    data object ManageServices : AppSubScreen
    data object ManageSchedule : AppSubScreen
    data object PublishPost : AppSubScreen
    data object Plans : AppSubScreen
    data object Admin : AppSubScreen
}

@Composable
fun TeuGostoApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { OnboardingPreferences(context.applicationContext) }
    val onboardingCompleted by prefs.onboardingCompleted.collectAsStateWithLifecycle(initialValue = null)
    val soundEnabled by prefs.soundEnabled.collectAsStateWithLifecycle(initialValue = true)
    val vibrationEnabled by prefs.vibrationEnabled.collectAsStateWithLifecycle(initialValue = true)
    val themeMode by prefs.themeMode.collectAsStateWithLifecycle(initialValue = AppThemeMode.SYSTEM)
    val feedback = rememberAppFeedback(soundEnabled = soundEnabled, vibrationEnabled = vibrationEnabled)

    var currentUser by remember { mutableStateOf<FirebaseUser?>(null) }
    DisposableEffect(Unit) {
        val auth = Firebase.auth
        currentUser = auth.currentUser
        val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    var splashDone by remember { mutableStateOf(false) }
    var autoSignInAttempted by remember { mutableStateOf(false) }

    TeuGostoTheme(themeMode = themeMode) {
        CompositionLocalProvider(LocalAppFeedback provides feedback) {
            if (!splashDone || onboardingCompleted == null) {
                SplashScreen(onFinished = { splashDone = true })
                return@CompositionLocalProvider
            }

            if (onboardingCompleted == false) {
                OnboardingScreen(
                    onFinish = {
                        scope.launch { prefs.markOnboardingCompleted() }
                    }
                )
                return@CompositionLocalProvider
            }

            val credentialManager = remember(context) { CredentialManager.create(context) }

            LaunchedEffect(Unit) {
                if (!autoSignInAttempted) {
                    autoSignInAttempted = true
                    attemptAutoSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                        onUnauthenticated = { currentUser = Firebase.auth.currentUser },
                        scope = scope
                    )
                }
            }

            val user = currentUser
            if (user == null) {
                AuthScreen(
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
                return@CompositionLocalProvider
            }

            key(user.uid) {
                AuthenticatedShell(
                    firebaseUser = user,
                    soundEnabled = soundEnabled,
                    vibrationEnabled = vibrationEnabled,
                    themeMode = themeMode,
                    onToggleSound = { enabled ->
                        scope.launch { prefs.setSoundEnabled(enabled) }
                    },
                    onToggleVibration = { enabled ->
                        scope.launch { prefs.setVibrationEnabled(enabled) }
                    },
                    onSelectThemeMode = { mode ->
                        scope.launch { prefs.setThemeMode(mode) }
                    },
                    onSignOut = {
                        feedback.tap()
                        signOutUser(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = { currentUser = null }
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedShell(
    firebaseUser: FirebaseUser,
    soundEnabled: Boolean,
    vibrationEnabled: Boolean,
    themeMode: AppThemeMode,
    onToggleSound: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSignOut: () -> Unit
) {
    val vm: TeuGostoViewModel = viewModel(
        key = firebaseUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]
                    ?: error("Application context indisponível.")
                TeuGostoViewModel(
                    repository = TeuGostoRepository(app),
                    currentUserId = firebaseUser.uid,
                    currentUserEmail = firebaseUser.email.orEmpty(),
                    currentUserDisplayName = firebaseUser.displayName.orEmpty(),
                    currentUserPhotoUrl = firebaseUser.photoUrl?.toString().orEmpty(),
                    emailVerified = firebaseUser.isEmailVerified
                )
            }
        }
    )

    val feedback = LocalAppFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.snackbarMessage.collect { msg ->
            if (msg.contains("Erro", ignoreCase = true) || msg.contains("Não foi possível", ignoreCase = true) || msg.contains("recusad", ignoreCase = true)) {
                feedback.error()
            } else {
                feedback.success()
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    val userAccountState by vm.userAccountState.collectAsStateWithLifecycle()
    val myProProfile by vm.myProProfile.collectAsStateWithLifecycle()
    val publicPostsState by vm.publicPostsState.collectAsStateWithLifecycle()
    val approvedProsState by vm.approvedProsState.collectAsStateWithLifecycle()
    val activeServices by vm.activeServices.collectAsStateWithLifecycle()
    val myServices by vm.myServices.collectAsStateWithLifecycle()
    val myLikes by vm.myLikes.collectAsStateWithLifecycle()
    val mySaved by vm.mySaved.collectAsStateWithLifecycle()
    val myFollowing by vm.myFollowing.collectAsStateWithLifecycle()
    val myBlocked by vm.myBlocked.collectAsStateWithLifecycle()
    val myBookingsState by vm.myBookingsState.collectAsStateWithLifecycle()
    val myNotifications by vm.myNotifications.collectAsStateWithLifecycle()
    val unreadCount by vm.unreadNotificationCount.collectAsStateWithLifecycle()
    var lastUnreadCount by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(unreadCount) {
        val prev = lastUnreadCount
        if (prev != null && unreadCount > prev) {
            feedback.notifyAlert()
        }
        lastUnreadCount = unreadCount
    }
    val mySubscription by vm.mySubscription.collectAsStateWithLifecycle()
    val myPayments by vm.myPayments.collectAsStateWithLifecycle()
    val settings by vm.platformSettings.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val adminUsers by vm.adminUsers.collectAsStateWithLifecycle()
    val adminPayments by vm.adminPayments.collectAsStateWithLifecycle()
    val adminReports by vm.adminReports.collectAsStateWithLifecycle()
    val adminAuditLogs by vm.adminAuditLogs.collectAsStateWithLifecycle()

    var clientTab by remember { mutableStateOf(ClientTab.HOME) }
    var proTab by remember { mutableStateOf(ProTab.DASHBOARD) }
    var isProMode by remember { mutableStateOf(false) }
    var roleInitialized by remember { mutableStateOf(false) }
    var subScreen by remember { mutableStateOf<AppSubScreen?>(null) }

    val currentAccount = (userAccountState as? UiState.Success)?.data
    LaunchedEffect(currentAccount?.role) {
        if (!roleInitialized && currentAccount != null) {
            isProMode = currentAccount.role == "professional"
            roleInitialized = true
        }
    }

    val realPosts = (publicPostsState as? UiState.Success)?.data.orEmpty()
    val realPros = (approvedProsState as? UiState.Success)?.data.orEmpty()
    val myBookingsList = (myBookingsState as? UiState.Success)?.data.orEmpty()
    val myPosts = remember(realPosts, vm.currentUserId) {
        realPosts.filter { it.authorId == vm.currentUserId }
    }
    val myPostCountThisMonth = remember(myPosts) {
        val now = Calendar.getInstance()
        val year = now.get(Calendar.YEAR)
        val month = now.get(Calendar.MONTH)
        myPosts.count { post ->
            val ts = post.createdAt?.toDate() ?: return@count false
            val cal = Calendar.getInstance().apply { time = ts }
            cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == month
        }
    }

    fun resolveProfileForPost(post: WorkPost): ProfessionalProfile? {
        return realPros.firstOrNull { it.ownerId == post.authorId }
            ?: myProProfile?.takeIf { it.ownerId == post.authorId }
    }

    fun resolveServicesForPro(pro: ProfessionalProfile): List<BeautyService> {
        val fromActive = activeServices.filter { it.ownerId == pro.ownerId && it.active }
        return if (pro.ownerId == vm.currentUserId) myServices.filter { it.active }.ifEmpty { fromActive } else fromActive
    }

    fun openBookingFromPost(post: WorkPost) {
        val pro = resolveProfileForPost(post)
        if (pro == null) {
            vm.notify("Perfil profissional ainda indisponível para marcação.")
            return
        }
        val proServices = resolveServicesForPro(pro)
        val matchedService = proServices.firstOrNull { it.id == post.serviceId }
            ?: proServices.firstOrNull { it.name.equals(post.serviceName, ignoreCase = true) }
        subScreen = AppSubScreen.BookingFlow(pro, matchedService)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 84.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    ) { _ ->
        when (val accState = userAccountState) {
            is UiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                LoadingView()
            }

            is UiState.Error -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                ErrorStateView(accState.message)
            }

            is UiState.Success -> {
                val account = accState.data
                if (account == null) {
                    AccountSetupScreen(
                        initialName = vm.currentUserDisplayName,
                        isBusy = isBusy,
                        onComplete = { role, fullName, phone, province, municipality, neighborhood ->
                            vm.launchAction(
                                successMsg = "Conta criada com sucesso!",
                                onSuccess = {
                                    isProMode = role == "professional"
                                    roleInitialized = true
                                    if (role == "professional") {
                                        subScreen = AppSubScreen.ProSetup
                                    }
                                }
                            ) {
                                vm.repository.ensureUserAccount(
                                    fullName = fullName,
                                    email = vm.currentUserEmail,
                                    photoUrl = vm.currentUserPhotoUrl,
                                    role = role,
                                    phone = phone,
                                    province = province,
                                    municipality = municipality,
                                    neighborhood = neighborhood,
                                    acceptedTerms = true
                                )
                            }
                        }
                    )
                } else {
                    val activeSub = subScreen
                    if (activeSub != null) {
                        when (activeSub) {
                            is AppSubScreen.Profile -> {
                                ProfessionalProfileScreen(
                                    pro = activeSub.pro,
                                    posts = realPosts,
                                    services = resolveServicesForPro(activeSub.pro),
                                    following = activeSub.pro.ownerId in myFollowing,
                                    isOwnProfile = activeSub.pro.ownerId == vm.currentUserId,
                                    repository = vm.repository,
                                    onBack = { subScreen = null },
                                    onToggleFollow = {
                                        val isFollowing = activeSub.pro.ownerId in myFollowing
                                        vm.launchAction {
                                            vm.repository.toggleFollow(
                                                activeSub.pro.ownerId,
                                                isFollowing,
                                                activeSub.pro.followerCount
                                            )
                                        }
                                    },
                                    onBookService = { srv ->
                                        subScreen = AppSubScreen.BookingFlow(activeSub.pro, srv)
                                    },
                                    onReplyReview = { reviewId, reply ->
                                        vm.launchAction(successMsg = "Resposta publicada.") {
                                            vm.repository.replyToReview(reviewId, reply)
                                        }
                                    }
                                )
                            }

                            is AppSubScreen.BookingFlow -> {
                                BookingFlowScreen(
                                    pro = activeSub.pro,
                                    services = resolveServicesForPro(activeSub.pro),
                                    initialService = activeSub.initialService,
                                    existingBookings = myBookingsList,
                                    computeSlots = vm::computeAvailableSlots,
                                    isBusy = isBusy,
                                    onBack = { subScreen = null },
                                    onConfirm = { service, dateKey, timeSlot, locationType, notes ->
                                        vm.launchAction(
                                            successMsg = "Marcação enviada para ${activeSub.pro.businessName}!",
                                            onSuccess = {
                                                subScreen = null
                                                isProMode = false
                                                clientTab = ClientTab.BOOKINGS
                                            }
                                        ) {
                                            vm.repository.createBooking(
                                                clientName = account.fullName,
                                                pro = activeSub.pro,
                                                service = service,
                                                dateKey = dateKey,
                                                timeSlot = timeSlot,
                                                locationType = locationType,
                                                notes = notes
                                            )
                                        }
                                    }
                                )
                            }

                            is AppSubScreen.ProfileSaved -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.background)
                                        .windowInsetsPadding(WindowInsets.statusBars)
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                ) {
                                    SavedPostsScreen(
                                        postsState = publicPostsState,
                                        savedIds = mySaved,
                                        onBack = { subScreen = null },
                                        onUnsave = { post ->
                                            vm.launchAction { vm.repository.toggleSave(post.id, true) }
                                        },
                                        onBookFromPost = ::openBookingFromPost
                                    )
                                }
                            }

                            is AppSubScreen.Notifications -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.background)
                                        .windowInsetsPadding(WindowInsets.statusBars)
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                ) {
                                    NotificationsScreen(
                                        notifications = myNotifications,
                                        onBack = { subScreen = null },
                                        onMarkRead = { id ->
                                            vm.launchAction { vm.repository.markNotificationRead(id) }
                                        }
                                    )
                                }
                            }

                            is AppSubScreen.ProSetup -> {
                                ProSetupScreen(
                                    existingProfile = myProProfile,
                                    defaultName = account.fullName,
                                    defaultPhoto = account.photoUrl.ifBlank { vm.currentUserPhotoUrl },
                                    isBusy = isBusy,
                                    onBack = { subScreen = null },
                                    onSave = { fullName, businessName, bio, photoUrl, coverUrl, categories, province, municipality, neighborhood, serviceMode, addressLabel, whatsapp, showContact, workDays, openTime, closeTime, breakStart, breakEnd, blockedDates ->
                                        vm.launchAction(
                                            successMsg = "Perfil profissional guardado!",
                                            onSuccess = {
                                                isProMode = true
                                                subScreen = null
                                            }
                                        ) {
                                            vm.repository.saveProfessionalProfile(
                                                fullName = fullName,
                                                businessName = businessName,
                                                bio = bio,
                                                photoUrl = photoUrl,
                                                coverUrl = coverUrl,
                                                categories = categories,
                                                province = province,
                                                municipality = municipality,
                                                neighborhood = neighborhood,
                                                serviceMode = serviceMode,
                                                addressLabel = addressLabel,
                                                whatsappNumber = whatsapp,
                                                showContact = showContact,
                                                workDays = workDays,
                                                openTime = openTime,
                                                closeTime = closeTime,
                                                breakStart = breakStart,
                                                breakEnd = breakEnd,
                                                blockedDates = blockedDates
                                            )
                                        }
                                    }
                                )
                            }

                            is AppSubScreen.ManageServices -> {
                                ManageServicesScreen(
                                    services = myServices,
                                    isBusy = isBusy,
                                    onBack = { subScreen = null },
                                    onSaveService = { id, category, name, desc, priceKz, duration, active ->
                                        vm.launchAction(successMsg = "Serviço guardado!") {
                                            vm.repository.saveService(
                                                existingId = id,
                                                category = category,
                                                name = name,
                                                description = desc,
                                                priceKz = priceKz,
                                                durationMinutes = duration,
                                                photoUrl = "",
                                                active = active
                                            )
                                        }
                                    },
                                    onDeleteService = { serviceId ->
                                        vm.launchAction(successMsg = "Serviço eliminado.") {
                                            vm.repository.deleteService(serviceId)
                                        }
                                    }
                                )
                            }

                            is AppSubScreen.ManageSchedule -> {
                                val pro = myProProfile
                                if (pro == null) {
                                    subScreen = AppSubScreen.ProSetup
                                } else {
                                    ScheduleManagementScreen(
                                        proProfile = pro,
                                        isBusy = isBusy,
                                        onBack = { subScreen = null },
                                        onSaveSchedule = { workDays, open, close, breakStart, breakEnd, blockedDates ->
                                            vm.launchAction(
                                                successMsg = "Horário atualizado!",
                                                onSuccess = { subScreen = null }
                                            ) {
                                                vm.repository.saveProfessionalProfile(
                                                    fullName = pro.fullName,
                                                    businessName = pro.businessName,
                                                    bio = pro.bio,
                                                    photoUrl = pro.photoUrl,
                                                    coverUrl = pro.coverUrl,
                                                    categories = pro.categories,
                                                    province = pro.province,
                                                    municipality = pro.municipality,
                                                    neighborhood = pro.neighborhood,
                                                    serviceMode = pro.serviceMode,
                                                    addressLabel = pro.addressLabel,
                                                    whatsappNumber = pro.whatsappNumber,
                                                    showContact = pro.showContact,
                                                    workDays = workDays,
                                                    openTime = open,
                                                    closeTime = close,
                                                    breakStart = breakStart,
                                                    breakEnd = breakEnd,
                                                    blockedDates = blockedDates
                                                )
                                            }
                                        }
                                    )
                                }
                            }

                            is AppSubScreen.PublishPost -> {
                                PublishPostScreen(
                                    proProfile = myProProfile,
                                    services = myServices.filter { it.active },
                                    subscription = mySubscription,
                                    settings = settings,
                                    myPostCountThisMonth = myPostCountThisMonth,
                                    isBusy = isBusy,
                                    onBack = { subScreen = null },
                                    onNeedSetup = { subScreen = AppSubScreen.ProSetup },
                                    onOpenPlans = { subScreen = AppSubScreen.Plans },
                                    onPublish = { category, caption, imageUrls, service, priceKz, location ->
                                        val pro = myProProfile
                                        if (pro == null) {
                                            subScreen = AppSubScreen.ProSetup
                                        } else {
                                            vm.launchAction(
                                                successMsg = "Publicação partilhada no feed!",
                                                onSuccess = { subScreen = null }
                                            ) {
                                                vm.repository.publishPost(
                                                    businessName = pro.businessName,
                                                    authorPhotoUrl = pro.photoUrl,
                                                    locationLabel = location,
                                                    category = category,
                                                    caption = caption,
                                                    imageUrls = imageUrls,
                                                    serviceId = service?.id.orEmpty(),
                                                    serviceName = service?.name.orEmpty(),
                                                    priceKz = priceKz
                                                )
                                            }
                                        }
                                    }
                                )
                            }

                            is AppSubScreen.Plans -> {
                                PremiumPlansScreen(
                                    settings = settings,
                                    subscription = mySubscription,
                                    myPayments = myPayments,
                                    isBusy = isBusy,
                                    onBack = { subScreen = null },
                                    onSubmitPayment = { planType, amountKz, refCode, note ->
                                        vm.launchAction(
                                            successMsg = "Comprovativo enviado para análise!"
                                        ) {
                                            vm.repository.submitManualPayment(
                                                proBusinessName = myProProfile?.businessName ?: account.fullName,
                                                planType = planType,
                                                amountKz = amountKz,
                                                referenceCode = refCode,
                                                proofNote = note
                                            )
                                        }
                                    }
                                )
                            }

                            is AppSubScreen.Admin -> {
                                AdminPanelScreen(
                                    isAdmin = vm.isAdmin,
                                    users = adminUsers,
                                    payments = adminPayments,
                                    reports = adminReports,
                                    auditLogs = adminAuditLogs,
                                    settings = settings,
                                    isBusy = isBusy,
                                    onBack = { subScreen = null },
                                    onReviewPayment = { payment, approve, note ->
                                        vm.launchAction(
                                            successMsg = if (approve) "Pagamento aprovado e plano ativado." else "Pagamento recusado."
                                        ) {
                                            vm.repository.adminReviewPayment(payment, approve, note)
                                        }
                                    },
                                    onSetUserStatus = { userId, suspend ->
                                        vm.launchAction(
                                            successMsg = if (suspend) "Conta suspensa." else "Conta reativada."
                                        ) {
                                            vm.repository.adminSetUserStatus(userId, suspend)
                                        }
                                    },
                                    onModeratePost = { postId, visibility, reportId ->
                                        vm.launchAction(successMsg = "Publicação moderada.") {
                                            vm.repository.adminModeratePost(postId, visibility, reportId)
                                        }
                                    },
                                    onDismissReport = { reportId ->
                                        vm.launchAction(successMsg = "Denúncia arquivada.") {
                                            vm.repository.adminDismissReport(reportId)
                                        }
                                    },
                                    onUpdateSettings = { updated ->
                                        vm.launchAction(successMsg = "Configurações atualizadas.") {
                                            vm.repository.adminUpdateSettings(updated)
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                                .windowInsetsPadding(WindowInsets.statusBars)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (!isProMode) {
                                    when (clientTab) {
                                        ClientTab.HOME -> FeedScreen(
                                            postsState = publicPostsState,
                                            prosState = approvedProsState,
                                            myLikes = myLikes,
                                            mySaved = mySaved,
                                            myFollowing = myFollowing,
                                            myBlocked = myBlocked,
                                            unreadNotifications = unreadCount,
                                            currentUserId = vm.currentUserId,
                                            repository = vm.repository,
                                            onOpenSearch = { clientTab = ClientTab.EXPLORE },
                                            onOpenNotifications = { subScreen = AppSubScreen.Notifications },
                                            onOpenProfile = { pro -> subScreen = AppSubScreen.Profile(pro) },
                                            onBookFromPost = ::openBookingFromPost,
                                            onLike = { post, currentlyLiked ->
                                                vm.launchAction { vm.repository.toggleLike(post, currentlyLiked) }
                                            },
                                            onSave = { post, currentlySaved ->
                                                vm.launchAction(
                                                    successMsg = if (!currentlySaved) "Guardado nos teus favoritos." else null
                                                ) { vm.repository.toggleSave(post.id, currentlySaved) }
                                            },
                                            onFollow = { proId, currentlyFollowing, currentCount ->
                                                vm.launchAction {
                                                    vm.repository.toggleFollow(proId, currentlyFollowing, currentCount)
                                                }
                                            },
                                            onAddComment = { post, text, replyToId ->
                                                vm.launchAction {
                                                    vm.repository.addComment(
                                                        post = post,
                                                        authorName = account.fullName,
                                                        authorPhotoUrl = account.photoUrl,
                                                        text = text,
                                                        replyToId = replyToId
                                                    )
                                                }
                                            },
                                            onDeleteComment = { postId, commentId ->
                                                vm.launchAction(successMsg = "Comentário eliminado.") {
                                                    vm.repository.deleteComment(postId, commentId)
                                                }
                                            },
                                            onReportPost = { postId, reason ->
                                                vm.launchAction(successMsg = "Denúncia enviada para análise.") {
                                                    vm.repository.submitReport("post", postId, reason)
                                                }
                                            },
                                            onBlockUser = { targetUid ->
                                                vm.launchAction(successMsg = "Utilizador bloqueado.") {
                                                    vm.repository.blockUser(targetUid)
                                                }
                                            },
                                            onOpenPublish = null
                                        )

                                        ClientTab.EXPLORE -> ExploreScreen(
                                            prosState = approvedProsState,
                                            services = activeServices,
                                            myBlocked = myBlocked,
                                            onOpenProfile = { pro -> subScreen = AppSubScreen.Profile(pro) }
                                        )

                                        ClientTab.SAVED -> SavedPostsScreen(
                                            postsState = publicPostsState,
                                            savedIds = mySaved,
                                            onBack = null,
                                            onUnsave = { post ->
                                                vm.launchAction { vm.repository.toggleSave(post.id, true) }
                                            },
                                            onBookFromPost = ::openBookingFromPost
                                        )

                                        ClientTab.BOOKINGS -> BookingsScreen(
                                            bookingsState = myBookingsState,
                                            currentUserId = vm.currentUserId,
                                            isProView = false,
                                            onUpdateStatus = { booking, newStatus ->
                                                vm.launchAction(successMsg = "Estado atualizado.") {
                                                    vm.repository.updateBookingStatus(booking, newStatus)
                                                }
                                            },
                                            onSubmitReview = { booking, rating, comment ->
                                                vm.launchAction(successMsg = "Obrigado pela tua avaliação!") {
                                                    vm.repository.submitReview(booking, account.fullName, rating, comment)
                                                }
                                            }
                                        )

                                        ClientTab.PROFILE -> ProfileSettingsScreen(
                                            user = account,
                                            email = vm.currentUserEmail,
                                            photoUrl = account.photoUrl.ifBlank { vm.currentUserPhotoUrl },
                                            isProMode = false,
                                            isAdmin = vm.isAdmin,
                                            soundEnabled = soundEnabled,
                                            vibrationEnabled = vibrationEnabled,
                                            themeMode = themeMode,
                                            isBusy = isBusy,
                                            onToggleProMode = { enable ->
                                                if (enable) {
                                                    isProMode = true
                                                    if (myProProfile == null) subScreen = AppSubScreen.ProSetup
                                                }
                                            },
                                            onToggleSound = onToggleSound,
                                            onToggleVibration = onToggleVibration,
                                            onSelectThemeMode = onSelectThemeMode,
                                            onUpdateProfile = { fullName, phone, province, municipality, neighborhood, notifEnabled ->
                                                vm.launchAction(successMsg = "Perfil atualizado!") {
                                                    vm.repository.updateUserProfile(
                                                        fullName = fullName,
                                                        phone = phone,
                                                        province = province,
                                                        municipality = municipality,
                                                        neighborhood = neighborhood,
                                                        notificationsEnabled = notifEnabled
                                                    )
                                                }
                                            },
                                            onOpenSaved = { subScreen = AppSubScreen.ProfileSaved },
                                            onOpenProSetup = { subScreen = AppSubScreen.ProSetup },
                                            onOpenPlans = { subScreen = AppSubScreen.Plans },
                                            onOpenAdmin = { subScreen = AppSubScreen.Admin },
                                            onOpenNotifications = { subScreen = AppSubScreen.Notifications },
                                            onDeleteAccount = {
                                                vm.launchAction(
                                                    successMsg = "Conta eliminada.",
                                                    onSuccess = onSignOut
                                                ) { vm.repository.deleteMyAccount() }
                                            },
                                            onSignOut = onSignOut
                                        )
                                    }
                                } else {
                                    when (proTab) {
                                        ProTab.DASHBOARD -> ProDashboardScreen(
                                            proProfile = myProProfile,
                                            bookingsState = myBookingsState,
                                            myPosts = myPosts,
                                            subscription = mySubscription,
                                            currentUserId = vm.currentUserId,
                                            onOpenSetup = { subScreen = AppSubScreen.ProSetup },
                                            onOpenServices = { subScreen = AppSubScreen.ManageServices },
                                            onOpenSchedule = { subScreen = AppSubScreen.ManageSchedule },
                                            onOpenPublish = { subScreen = AppSubScreen.PublishPost },
                                            onOpenPlans = { subScreen = AppSubScreen.Plans },
                                            onOpenAllBookings = { proTab = ProTab.BOOKINGS },
                                            onOpenMyProfile = {
                                                myProProfile?.let { subScreen = AppSubScreen.Profile(it) }
                                                    ?: run { subScreen = AppSubScreen.ProSetup }
                                            }
                                        )

                                        ProTab.BOOKINGS -> BookingsScreen(
                                            bookingsState = myBookingsState,
                                            currentUserId = vm.currentUserId,
                                            isProView = true,
                                            onUpdateStatus = { booking, newStatus ->
                                                vm.launchAction(successMsg = "Estado atualizado.") {
                                                    vm.repository.updateBookingStatus(booking, newStatus)
                                                }
                                            },
                                            onSubmitReview = { _, _, _ -> }
                                        )

                                        ProTab.PUBLISH -> Unit // Opens PublishPost sub-screen directly

                                        ProTab.ACTIVITY -> NotificationsScreen(
                                            notifications = myNotifications,
                                            onBack = null,
                                            onMarkRead = { id ->
                                                vm.launchAction { vm.repository.markNotificationRead(id) }
                                            }
                                        )

                                        ProTab.PROFILE -> ProfileSettingsScreen(
                                            user = account,
                                            email = vm.currentUserEmail,
                                            photoUrl = account.photoUrl.ifBlank { vm.currentUserPhotoUrl },
                                            isProMode = true,
                                            isAdmin = vm.isAdmin,
                                            soundEnabled = soundEnabled,
                                            vibrationEnabled = vibrationEnabled,
                                            themeMode = themeMode,
                                            isBusy = isBusy,
                                            onToggleProMode = { enable ->
                                                isProMode = enable
                                            },
                                            onToggleSound = onToggleSound,
                                            onToggleVibration = onToggleVibration,
                                            onSelectThemeMode = onSelectThemeMode,
                                            onUpdateProfile = { fullName, phone, province, municipality, neighborhood, notifEnabled ->
                                                vm.launchAction(successMsg = "Perfil atualizado!") {
                                                    vm.repository.updateUserProfile(
                                                        fullName = fullName,
                                                        phone = phone,
                                                        province = province,
                                                        municipality = municipality,
                                                        neighborhood = neighborhood,
                                                        notificationsEnabled = notifEnabled
                                                    )
                                                }
                                            },
                                            onOpenSaved = { subScreen = AppSubScreen.ProfileSaved },
                                            onOpenProSetup = { subScreen = AppSubScreen.ProSetup },
                                            onOpenPlans = { subScreen = AppSubScreen.Plans },
                                            onOpenAdmin = { subScreen = AppSubScreen.Admin },
                                            onOpenNotifications = { subScreen = AppSubScreen.Notifications },
                                            onDeleteAccount = {
                                                vm.launchAction(
                                                    successMsg = "Conta eliminada.",
                                                    onSuccess = onSignOut
                                                ) { vm.repository.deleteMyAccount() }
                                            },
                                            onSignOut = onSignOut
                                        )
                                    }
                                }
                            }

                            val avatarUrl = account.photoUrl.ifBlank { vm.currentUserPhotoUrl }
                            if (!isProMode) {
                                ClientBottomNavBar(
                                    selectedTab = clientTab,
                                    userPhotoUrl = avatarUrl,
                                    userName = account.fullName,
                                    unreadCount = unreadCount,
                                    onSelect = { selected -> clientTab = selected },
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            } else {
                                ProBottomNavBar(
                                    selectedTab = proTab,
                                    userPhotoUrl = avatarUrl,
                                    userName = account.fullName,
                                    unreadCount = unreadCount,
                                    onSelect = { selected ->
                                        if (selected == ProTab.PUBLISH) {
                                            subScreen = if (myProProfile == null) {
                                                AppSubScreen.ProSetup
                                            } else {
                                                AppSubScreen.PublishPost
                                            }
                                        } else {
                                            proTab = selected
                                        }
                                    },
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
