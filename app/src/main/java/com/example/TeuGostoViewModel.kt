package com.example

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class TeuGostoViewModel(
    val repository: TeuGostoRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserDisplayName: String,
    val currentUserPhotoUrl: String,
    val emailVerified: Boolean
) : ViewModel() {

    val isAdmin: Boolean =
        emailVerified && currentUserEmail.equals(AdminConfig.VERIFIED_ADMIN_EMAIL, ignoreCase = true)

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private fun <T> Flow<T>.toSafeUiState(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("TeuGostoVM", "Erro em $tag", rootError)
                emit(UiState.Error(friendlyFirestoreMessage(rootError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private fun <T> Flow<T>.toSafeState(initial: T, tag: String): StateFlow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w("TeuGostoVM", "Erro em $tag", firestoreError ?: error)
            emit(initial)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = initial
        )

    val userAccountState: StateFlow<UiState<UserAccount?>> =
        repository.observeUser(currentUserId).toSafeUiState("user")

    val myProProfile: StateFlow<ProfessionalProfile?> =
        repository.observeMyProProfile(currentUserId).toSafeState(null, "myProProfile")

    val publicPostsState: StateFlow<UiState<List<WorkPost>>> =
        repository.observePublicPosts().toSafeUiState("posts")

    val approvedProsState: StateFlow<UiState<List<ProfessionalProfile>>> =
        repository.observeApprovedPros().toSafeUiState("pros")

    val activeServices: StateFlow<List<BeautyService>> =
        repository.observeActiveServices().toSafeState(emptyList(), "services")

    val myServices: StateFlow<List<BeautyService>> =
        repository.observeMyServices(currentUserId).toSafeState(emptyList(), "myServices")

    val myLikes: StateFlow<Set<String>> =
        repository.observeMyLikes(currentUserId).toSafeState(emptySet(), "likes")

    val mySaved: StateFlow<Set<String>> =
        repository.observeMySaved(currentUserId).toSafeState(emptySet(), "saved")

    val myFollowing: StateFlow<Set<String>> =
        repository.observeMyFollowing(currentUserId).toSafeState(emptySet(), "following")

    val myBlocked: StateFlow<Set<String>> =
        repository.observeMyBlocked(currentUserId).toSafeState(emptySet(), "blocked")

    val myBookingsState: StateFlow<UiState<List<Booking>>> =
        repository.observeMyBookings(currentUserId).toSafeUiState("bookings")

    val myNotifications: StateFlow<List<AppNotification>> =
        repository.observeMyNotifications(currentUserId).toSafeState(emptyList(), "notifications")

    val mySubscription: StateFlow<SubscriptionRecord?> =
        repository.observeMySubscription(currentUserId).toSafeState(null, "subscription")

    val myPayments: StateFlow<List<PaymentSubmission>> =
        repository.observeMyPayments(currentUserId).toSafeState(emptyList(), "payments")

    val platformSettings: StateFlow<PlatformSettings> =
        repository.observeSettings().toSafeState(PlatformSettings(), "settings")

    val activePromotions: StateFlow<List<Promotion>> =
        repository.observeActivePromotions().toSafeState(emptyList(), "promotions")

    // Admin streams only activated when verified admin observes them
    val adminUsers: StateFlow<List<UserAccount>> =
        if (isAdmin) repository.observeAllUsersAdmin().toSafeState(emptyList(), "adminUsers")
        else MutableStateFlow(emptyList())

    val adminPayments: StateFlow<List<PaymentSubmission>> =
        if (isAdmin) repository.observeAllPaymentsAdmin().toSafeState(emptyList(), "adminPayments")
        else MutableStateFlow(emptyList())

    val adminReports: StateFlow<List<ReportRecord>> =
        if (isAdmin) repository.observeAllReportsAdmin().toSafeState(emptyList(), "adminReports")
        else MutableStateFlow(emptyList())

    val adminAuditLogs: StateFlow<List<AuditLog>> =
        if (isAdmin) repository.observeAuditLogsAdmin().toSafeState(emptyList(), "adminAuditLogs")
        else MutableStateFlow(emptyList())

    val unreadNotificationCount: StateFlow<Int> = myNotifications
        .map { list -> list.count { !it.read } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    fun notify(message: String) {
        _snackbarMessage.tryEmit(message)
    }

    fun launchAction(successMsg: String? = null, onSuccess: () -> Unit = {}, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = block()
                res.onSuccess {
                    if (!successMsg.isNullOrBlank()) notify(successMsg)
                    onSuccess()
                }.onFailure { err ->
                    notify(
                        if (err is IllegalArgumentException || err is IllegalStateException)
                            err.message ?: "Verifica os dados introduzidos."
                        else friendlyFirestoreMessage(err)
                    )
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun computeAvailableSlots(
        pro: ProfessionalProfile,
        serviceDurationMinutes: Long,
        dateKey: String,
        existingBookings: List<Booking>
    ): List<String> {
        if (pro.blockedDates.contains(dateKey)) return emptyList()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsed = try { sdf.parse(dateKey) } catch (_: Exception) { null } ?: return emptyList()
        val targetCal = Calendar.getInstance().apply { time = parsed }
        val dayName = when (targetCal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "Seg"
            Calendar.TUESDAY -> "Ter"
            Calendar.WEDNESDAY -> "Qua"
            Calendar.THURSDAY -> "Qui"
            Calendar.FRIDAY -> "Sex"
            Calendar.SATURDAY -> "Sáb"
            else -> "Dom"
        }
        if (pro.workDays.isNotEmpty() && !pro.workDays.contains(dayName)) return emptyList()

        val openMin = parseMinutes(pro.openTime) ?: (9 * 60)
        val closeMin = parseMinutes(pro.closeTime) ?: (19 * 60)
        val breakStartMin = parseMinutes(pro.breakStart)
        val breakEndMin = parseMinutes(pro.breakEnd)
        val duration = serviceDurationMinutes.toInt().coerceAtLeast(15)

        val nowCal = Calendar.getInstance()
        val todayKey = sdf.format(nowCal.time)
        val nowMinutes = if (dateKey == todayKey) nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE) else -1

        val activeDayBookings = existingBookings.filter {
            it.proId == pro.ownerId &&
                it.dateKey == dateKey &&
                it.statusEnum != BookingStatus.CANCELLED &&
                it.statusEnum != BookingStatus.REFUSED
        }.mapNotNull { b ->
            val start = parseMinutes(b.timeSlot) ?: return@mapNotNull null
            start to (start + b.durationMinutes.toInt().coerceAtLeast(15))
        }

        val slots = mutableListOf<String>()
        var cursor = openMin
        while (cursor + duration <= closeMin) {
            val end = cursor + duration
            val inPast = nowMinutes >= 0 && cursor <= nowMinutes + 15
            val overlapsBreak = breakStartMin != null && breakEndMin != null && breakEndMin > breakStartMin &&
                cursor < breakEndMin && end > breakStartMin
            val overlapsBooking = activeDayBookings.any { (bs, be) -> cursor < be && end > bs }
            if (!inPast && !overlapsBreak && !overlapsBooking) {
                slots.add(String.format(Locale.US, "%02d:%02d", cursor / 60, cursor % 60))
            }
            cursor += 30
        }
        return slots
    }

    private fun parseMinutes(hhmm: String): Int? {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }
}
