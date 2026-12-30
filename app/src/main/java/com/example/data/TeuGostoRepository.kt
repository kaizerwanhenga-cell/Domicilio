package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TeuGostoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Sessão expirada. Inicia sessão com Google para continuar.")

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, expectedUid: String? = null): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    // --- USER ACCOUNT ---
    fun observeUser(userId: String): Flow<UserAccount?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(UserAccount::class.java, estimate) else null
                }
                .logAndRethrow(OperationType.GET, path, userId)
        )
    }

    suspend fun ensureUserAccount(
        fullName: String,
        email: String,
        photoUrl: String,
        role: String,
        phone: String = "",
        province: String = "Luanda",
        municipality: String = "",
        neighborhood: String = "",
        acceptedTerms: Boolean = true
    ): Result<Unit> = runMutation(OperationType.WRITE, "users") {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid)
        val snap = ref.get().await()
        val cleanName = fullName.trim().ifBlank { "Utilizador" }.take(80)
        val safeRole = if (role == "professional") "professional" else "client"
        if (!snap.exists()) {
            val payload = mapOf(
                "userId" to uid,
                "fullName" to cleanName,
                "email" to email.trim().take(120),
                "phone" to phone.trim().take(30),
                "role" to safeRole,
                "status" to "active",
                "photoUrl" to photoUrl.take(1024),
                "province" to province.take(60),
                "municipality" to municipality.take(60),
                "neighborhood" to neighborhood.take(80),
                "notificationsEnabled" to true,
                "acceptedTerms" to acceptedTerms,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
        } else {
            val updates = mapOf(
                "fullName" to cleanName,
                "phone" to phone.trim().take(30),
                "role" to safeRole,
                "province" to province.take(60),
                "municipality" to municipality.take(60),
                "neighborhood" to neighborhood.take(80),
                "acceptedTerms" to acceptedTerms,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.update(updates).await()
        }
    }

    suspend fun updateUserProfile(
        fullName: String,
        phone: String,
        province: String,
        municipality: String,
        neighborhood: String,
        notificationsEnabled: Boolean,
        role: String? = null
    ): Result<Unit> = runMutation(OperationType.UPDATE, "users") {
        val uid = requireUserId()
        val cleanName = fullName.trim()
        require(cleanName.length in 2..80) { "O nome deve ter entre 2 e 80 caracteres." }
        val updates = mutableMapOf<String, Any>(
            "fullName" to cleanName,
            "phone" to phone.trim().take(30),
            "province" to province.take(60),
            "municipality" to municipality.take(60),
            "neighborhood" to neighborhood.take(80),
            "notificationsEnabled" to notificationsEnabled,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (role == "client" || role == "professional") {
            updates["role"] = role
        }
        db.collection("users").document(uid).update(updates).await()
    }

    suspend fun deleteMyAccount(): Result<Unit> = runMutation(OperationType.DELETE, "users") {
        val uid = requireUserId()
        db.collection("users").document(uid).delete().await()
    }

    // --- PUBLIC FEED & PROFILES ---
    fun observePublicPosts(): Flow<List<WorkPost>> = flow {
        val uid = requireUserId()
        val path = "posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WorkPost::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeApprovedPros(): Flow<List<ProfessionalProfile>> = flow {
        val uid = requireUserId()
        val path = "professionalProfiles"
        emitAll(
            db.collection(path)
                .whereEqualTo("approvalStatus", "approved")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ProfessionalProfile::class.java, estimate)
                        .sortedWith(compareByDescending<ProfessionalProfile> { it.featuredActive }.thenByDescending { it.ratingAvg })
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeMyProProfile(userId: String): Flow<ProfessionalProfile?> = flow {
        val path = "professionalProfiles/$userId"
        emitAll(
            db.collection("professionalProfiles").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(ProfessionalProfile::class.java, estimate) else null
                }
                .logAndRethrow(OperationType.GET, path, userId)
        )
    }

    fun observeActiveServices(): Flow<List<BeautyService>> = flow {
        val uid = requireUserId()
        val path = "services"
        emitAll(
            db.collection(path)
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap -> snap.toObjects(BeautyService::class.java, estimate) }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeMyServices(userId: String): Flow<List<BeautyService>> = flow {
        val path = "services"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerId", userId)
                .snapshots()
                .map { snap -> snap.toObjects(BeautyService::class.java, estimate) }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    fun observeComments(postId: String): Flow<List<PostComment>> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PostComment::class.java, estimate)
                        .filter { it.status == "visible" }
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeMyLikes(userId: String): Flow<Set<String>> = observeMarkerIds(userId, "likes")
    fun observeMySaved(userId: String): Flow<Set<String>> = observeMarkerIds(userId, "savedPosts")
    fun observeMyFollowing(userId: String): Flow<Set<String>> = observeMarkerIds(userId, "following")
    fun observeMyBlocked(userId: String): Flow<Set<String>> = observeMarkerIds(userId, "blockedUsers")

    private fun observeMarkerIds(userId: String, subcollection: String): Flow<Set<String>> = flow {
        val path = "users/$userId/$subcollection"
        emitAll(
            db.collection("users").document(userId).collection(subcollection)
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    fun observeMyBookings(userId: String): Flow<List<Booking>> = flow {
        val path = "bookings"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Booking::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    fun observeProReviews(proId: String): Flow<List<Review>> = flow {
        val uid = requireUserId()
        val path = "reviews"
        emitAll(
            db.collection(path)
                .whereEqualTo("proId", proId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Review::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeMyNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    fun observeMySubscription(proId: String): Flow<SubscriptionRecord?> = flow {
        val path = "subscriptions/$proId"
        emitAll(
            db.collection("subscriptions").document(proId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(SubscriptionRecord::class.java, estimate) else null
                }
                .logAndRethrow(OperationType.GET, path, proId)
        )
    }

    fun observeMyPayments(proId: String): Flow<List<PaymentSubmission>> = flow {
        val path = "payments"
        emitAll(
            db.collection(path)
                .whereEqualTo("proId", proId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentSubmission::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, proId)
        )
    }

    fun observeSettings(): Flow<PlatformSettings> = flow {
        val uid = requireUserId()
        val path = "settings/platform_config"
        emitAll(
            db.collection("settings").document("platform_config")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PlatformSettings::class.java, estimate) ?: PlatformSettings()
                    } else {
                        PlatformSettings()
                    }
                }
                .logAndRethrow(OperationType.GET, path, uid)
        )
    }

    fun observeActivePromotions(): Flow<List<Promotion>> = flow {
        val uid = requireUserId()
        val path = "promotions"
        emitAll(
            db.collection(path)
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap -> snap.toObjects(Promotion::class.java, estimate) }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    // --- ADMIN OBSERVERS ---
    fun observeAllUsersAdmin(): Flow<List<UserAccount>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").snapshots()
                .map { snap -> snap.toObjects(UserAccount::class.java, estimate) }
                .logAndRethrow(OperationType.LIST, "users", uid)
        )
    }

    fun observeAllPaymentsAdmin(): Flow<List<PaymentSubmission>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("payments").snapshots()
                .map { snap ->
                    snap.toObjects(PaymentSubmission::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "payments", uid)
        )
    }

    fun observeAllReportsAdmin(): Flow<List<ReportRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reports").snapshots()
                .map { snap ->
                    snap.toObjects(ReportRecord::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "reports", uid)
        )
    }

    fun observeAuditLogsAdmin(): Flow<List<AuditLog>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("auditLogs").snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "auditLogs", uid)
        )
    }

    // --- PROFESSIONAL SETUP & SERVICES ---
    suspend fun saveProfessionalProfile(
        fullName: String,
        businessName: String,
        bio: String,
        photoUrl: String,
        coverUrl: String,
        categories: List<String>,
        province: String,
        municipality: String,
        neighborhood: String,
        serviceMode: String,
        addressLabel: String,
        whatsappNumber: String,
        showContact: Boolean,
        workDays: List<String>,
        openTime: String,
        closeTime: String,
        breakStart: String,
        breakEnd: String,
        blockedDates: List<String>
    ): Result<Unit> = runMutation(OperationType.WRITE, "professionalProfiles") {
        val uid = requireUserId()
        val cleanBiz = businessName.trim()
        val cleanName = fullName.trim()
        require(cleanBiz.length in 2..80) { "O nome comercial deve ter entre 2 e 80 caracteres." }
        require(cleanName.length in 2..80) { "O nome completo deve ter entre 2 e 80 caracteres." }
        require(categories.isNotEmpty()) { "Seleciona pelo menos uma categoria." }

        val ref = db.collection("professionalProfiles").document(uid)
        val snap = ref.get().await()
        if (!snap.exists()) {
            val payload = mapOf(
                "ownerId" to uid,
                "fullName" to cleanName,
                "businessName" to cleanBiz,
                "bio" to bio.trim().take(400),
                "photoUrl" to photoUrl.take(1024),
                "coverUrl" to coverUrl.ifBlank { "drawable:img_hero_salon" }.take(1024),
                "categories" to categories.take(4),
                "province" to province.take(60),
                "municipality" to municipality.take(60),
                "neighborhood" to neighborhood.take(80),
                "serviceMode" to serviceMode,
                "addressLabel" to addressLabel.trim().take(160),
                "whatsappNumber" to whatsappNumber.trim().take(30),
                "showContact" to showContact,
                "workDays" to workDays.take(7),
                "openTime" to openTime.take(10),
                "closeTime" to closeTime.take(10),
                "breakStart" to breakStart.take(10),
                "breakEnd" to breakEnd.take(10),
                "blockedDates" to blockedDates.take(60),
                "approvalStatus" to "approved",
                "premiumActive" to false,
                "featuredActive" to false,
                "followerCount" to 0L,
                "postCount" to 0L,
                "ratingAvg" to 0.0,
                "ratingCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            val subRef = db.collection("subscriptions").document(uid)
            if (!subRef.get().await().exists()) {
                subRef.set(
                    mapOf(
                        "proId" to uid,
                        "plan" to "free",
                        "status" to "active",
                        "monthlyPostsUsed" to 0L,
                        "monthlyBookingsUsed" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } else {
            ref.update(
                mapOf(
                    "fullName" to cleanName,
                    "businessName" to cleanBiz,
                    "bio" to bio.trim().take(400),
                    "photoUrl" to photoUrl.take(1024),
                    "coverUrl" to coverUrl.ifBlank { "drawable:img_hero_salon" }.take(1024),
                    "categories" to categories.take(4),
                    "province" to province.take(60),
                    "municipality" to municipality.take(60),
                    "neighborhood" to neighborhood.take(80),
                    "serviceMode" to serviceMode,
                    "addressLabel" to addressLabel.trim().take(160),
                    "whatsappNumber" to whatsappNumber.trim().take(30),
                    "showContact" to showContact,
                    "workDays" to workDays.take(7),
                    "openTime" to openTime.take(10),
                    "closeTime" to closeTime.take(10),
                    "breakStart" to breakStart.take(10),
                    "breakEnd" to breakEnd.take(10),
                    "blockedDates" to blockedDates.take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        // Keep role synced to professional
        db.collection("users").document(uid).update(
            mapOf("role" to "professional", "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    suspend fun saveService(
        existingId: String?,
        category: BeautyCategory,
        name: String,
        description: String,
        priceKz: Long,
        durationMinutes: Long,
        photoUrl: String,
        active: Boolean
    ): Result<Unit> = runMutation(OperationType.WRITE, "services") {
        val uid = requireUserId()
        val cleanName = name.trim()
        require(cleanName.length in 2..80) { "O nome do serviço deve ter entre 2 e 80 caracteres." }
        require(priceKz >= 0L) { "O preço não pode ser negativo." }
        require(durationMinutes in 10L..600L) { "A duração deve estar entre 10 e 600 minutos." }

        if (existingId.isNullOrBlank()) {
            val doc = db.collection("services").document()
            doc.set(
                mapOf(
                    "ownerId" to uid,
                    "category" to category.key,
                    "name" to cleanName,
                    "description" to description.trim().take(300),
                    "priceKz" to priceKz,
                    "durationMinutes" to durationMinutes,
                    "photoUrl" to photoUrl.take(1024),
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            db.collection("services").document(existingId).update(
                mapOf(
                    "category" to category.key,
                    "name" to cleanName,
                    "description" to description.trim().take(300),
                    "priceKz" to priceKz,
                    "durationMinutes" to durationMinutes,
                    "photoUrl" to photoUrl.take(1024),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun deleteService(serviceId: String): Result<Unit> = runMutation(OperationType.DELETE, "services/$serviceId") {
        requireUserId()
        db.collection("services").document(serviceId).delete().await()
    }

    // --- POSTS & SOCIAL INTERACTIONS ---
    suspend fun publishPost(
        businessName: String,
        authorPhotoUrl: String,
        locationLabel: String,
        category: BeautyCategory,
        caption: String,
        imageUrls: List<String>,
        serviceId: String,
        serviceName: String,
        priceKz: Long
    ): Result<Unit> = runMutation(OperationType.CREATE, "posts") {
        val uid = requireUserId()
        val cleanCaption = caption.trim()
        require(cleanCaption.isNotEmpty()) { "Adiciona uma descrição ao trabalho." }
        require(imageUrls.isNotEmpty()) { "Seleciona pelo menos uma fotografia." }

        val ref = db.collection("posts").document()
        ref.set(
            mapOf(
                "authorId" to uid,
                "businessName" to businessName.trim().take(80),
                "authorPhotoUrl" to authorPhotoUrl.take(1024),
                "locationLabel" to locationLabel.trim().take(120),
                "category" to category.key,
                "caption" to cleanCaption.take(1000),
                "imageUrls" to imageUrls.take(10),
                "serviceId" to serviceId.take(128),
                "serviceName" to serviceName.take(80),
                "priceKz" to priceKz.coerceAtLeast(0L),
                "visibility" to "public",
                "sponsored" to false,
                "highlighted" to false,
                "likeCount" to 0L,
                "commentCount" to 0L,
                "viewCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val proRef = db.collection("professionalProfiles").document(uid)
        val proSnap = proRef.get().await()
        if (proSnap.exists()) {
            proRef.update(
                mapOf(
                    "postCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> = runMutation(OperationType.DELETE, "posts/$postId") {
        requireUserId()
        db.collection("posts").document(postId).delete().await()
    }

    suspend fun toggleLike(post: WorkPost, currentlyLiked: Boolean): Result<Unit> =
        runMutation(OperationType.WRITE, "posts/${post.id}") {
            val uid = requireUserId()
            val markerRef = db.collection("users").document(uid).collection("likes").document(post.id)
            val postRef = db.collection("posts").document(post.id)
            if (currentlyLiked) {
                markerRef.delete().await()
                if (post.likeCount > 0) postRef.update("likeCount", FieldValue.increment(-1)).await()
            } else {
                markerRef.set(mapOf("targetId" to post.id, "createdAt" to FieldValue.serverTimestamp())).await()
                postRef.update("likeCount", FieldValue.increment(1)).await()
                if (post.authorId != uid) {
                    sendNotification(
                        recipientId = post.authorId,
                        type = "like",
                        title = "Novo gosto",
                        body = "Alguém gostou da tua publicação de ${BeautyCategory.fromKey(post.category).label}.",
                        targetId = post.id
                    )
                }
            }
        }

    suspend fun toggleSave(postId: String, currentlySaved: Boolean): Result<Unit> =
        runMutation(OperationType.WRITE, "savedPosts/$postId") {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("savedPosts").document(postId)
            if (currentlySaved) {
                ref.delete().await()
            } else {
                ref.set(mapOf("targetId" to postId, "createdAt" to FieldValue.serverTimestamp())).await()
            }
        }

    suspend fun toggleFollow(proId: String, currentlyFollowing: Boolean, currentCount: Long): Result<Unit> =
        runMutation(OperationType.WRITE, "following/$proId") {
            val uid = requireUserId()
            val markerRef = db.collection("users").document(uid).collection("following").document(proId)
            val proRef = db.collection("professionalProfiles").document(proId)
            if (currentlyFollowing) {
                markerRef.delete().await()
                if (currentCount > 0) proRef.update("followerCount", FieldValue.increment(-1)).await()
            } else {
                markerRef.set(mapOf("targetId" to proId, "createdAt" to FieldValue.serverTimestamp())).await()
                proRef.update("followerCount", FieldValue.increment(1)).await()
                if (proId != uid) {
                    sendNotification(
                        recipientId = proId,
                        type = "follower",
                        title = "Novo seguidor",
                        body = "Tens um novo seguidor no teu perfil profissional.",
                        targetId = uid
                    )
                }
            }
        }

    suspend fun blockUser(targetUid: String): Result<Unit> =
        runMutation(OperationType.WRITE, "blockedUsers/$targetUid") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("blockedUsers").document(targetUid)
                .set(mapOf("targetId" to targetUid, "createdAt" to FieldValue.serverTimestamp())).await()
        }

    suspend fun addComment(
        post: WorkPost,
        authorName: String,
        authorPhotoUrl: String,
        text: String,
        replyToId: String = ""
    ): Result<Unit> = runMutation(OperationType.CREATE, "posts/${post.id}/comments") {
        val uid = requireUserId()
        val clean = text.trim()
        require(clean.length in 1..500) { "O comentário deve ter entre 1 e 500 caracteres." }
        val ref = db.collection("posts").document(post.id).collection("comments").document()
        val payload = mutableMapOf<String, Any>(
            "authorId" to uid,
            "authorName" to authorName.ifBlank { "Cliente" }.take(80),
            "authorPhotoUrl" to authorPhotoUrl.take(1024),
            "text" to clean,
            "status" to "visible",
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (replyToId.isNotBlank()) payload["replyToId"] = replyToId
        ref.set(payload).await()
        db.collection("posts").document(post.id).update("commentCount", FieldValue.increment(1)).await()
        if (post.authorId != uid) {
            sendNotification(
                recipientId = post.authorId,
                type = "comment",
                title = "Novo comentário",
                body = "${authorName.ifBlank { "Um cliente" }} comentou: ${clean.take(80)}",
                targetId = post.id
            )
        }
    }

    suspend fun deleteComment(postId: String, commentId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "posts/$postId/comments/$commentId") {
            requireUserId()
            db.collection("posts").document(postId).collection("comments").document(commentId).delete().await()
            db.collection("posts").document(postId).update("commentCount", FieldValue.increment(-1)).await()
        }

    // --- BOOKINGS ---
    suspend fun createBooking(
        clientName: String,
        pro: ProfessionalProfile,
        service: BeautyService,
        dateKey: String,
        timeSlot: String,
        locationType: String,
        notes: String
    ): Result<String> = runMutation(OperationType.CREATE, "bookings") {
        val uid = requireUserId()
        val ref = db.collection("bookings").document()
        val locationLabel = if (locationType == "home") "Ao domicílio do cliente" else pro.locationDisplay
        ref.set(
            mapOf(
                "clientId" to uid,
                "clientName" to clientName.ifBlank { "Cliente" }.take(80),
                "proId" to pro.ownerId,
                "proBusinessName" to pro.businessName.take(80),
                "participantUids" to listOf(uid, pro.ownerId),
                "serviceId" to service.id,
                "serviceName" to service.name.take(80),
                "category" to service.category,
                "priceKz" to service.priceKz,
                "durationMinutes" to service.durationMinutes,
                "dateKey" to dateKey,
                "timeSlot" to timeSlot,
                "locationType" to locationType,
                "locationLabel" to locationLabel.take(160),
                "paymentMethod" to "Direto ao profissional",
                "notes" to notes.trim().take(300),
                "status" to "pending",
                "statusHistory" to listOf("pending"),
                "reviewed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        if (pro.ownerId != uid) {
            sendNotification(
                recipientId = pro.ownerId,
                type = "booking_new",
                title = "Nova marcação",
                body = "${clientName.ifBlank { "Um cliente" }} pediu ${service.name} em $dateKey às $timeSlot.",
                targetId = ref.id
            )
        }
        ref.id
    }

    suspend fun updateBookingStatus(
        booking: Booking,
        newStatus: BookingStatus
    ): Result<Unit> = runMutation(OperationType.UPDATE, "bookings/${booking.id}") {
        val uid = requireUserId()
        val newHistory = (booking.statusHistory + newStatus.key).takeLast(20)
        db.collection("bookings").document(booking.id).update(
            mapOf(
                "status" to newStatus.key,
                "statusHistory" to newHistory,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        val recipient = if (uid == booking.proId) booking.clientId else booking.proId
        val (notifType, notifTitle) = when (newStatus) {
            BookingStatus.CONFIRMED -> "booking_confirmed" to "Marcação confirmada"
            BookingStatus.REFUSED -> "booking_refused" to "Marcação recusada"
            BookingStatus.CANCELLED -> "booking_cancelled" to "Marcação cancelada"
            BookingStatus.COMPLETED -> "reminder" to "Serviço concluído"
            BookingStatus.PENDING -> "booking_new" to "Marcação atualizada"
        }
        if (recipient != uid) {
            sendNotification(
                recipientId = recipient,
                type = notifType,
                title = notifTitle,
                body = "${booking.serviceName} (${booking.dateKey} às ${booking.timeSlot}).",
                targetId = booking.id
            )
        }
    }

    // --- REVIEWS ---
    suspend fun submitReview(
        booking: Booking,
        clientName: String,
        rating: Int,
        comment: String
    ): Result<Unit> = runMutation(OperationType.CREATE, "reviews/${booking.id}") {
        val uid = requireUserId()
        require(booking.statusEnum == BookingStatus.COMPLETED) { "Só podes avaliar após conclusão do serviço." }
        require(rating in 1..5) { "Seleciona entre 1 e 5 estrelas." }

        db.collection("reviews").document(booking.id).set(
            mapOf(
                "bookingId" to booking.id,
                "clientId" to uid,
                "clientName" to clientName.ifBlank { "Cliente" }.take(80),
                "proId" to booking.proId,
                "rating" to rating.toLong(),
                "comment" to comment.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        db.collection("bookings").document(booking.id).update(
            mapOf(
                "reviewed" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun replyToReview(reviewId: String, reply: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "reviews/$reviewId") {
            requireUserId()
            db.collection("reviews").document(reviewId).update(
                mapOf(
                    "proReply" to reply.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- NOTIFICATIONS ---
    private suspend fun sendNotification(
        recipientId: String,
        type: String,
        title: String,
        body: String,
        targetId: String
    ) {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection("users").document(recipientId).collection("notifications").document()
                .set(
                    mapOf(
                        "senderId" to uid,
                        "type" to type,
                        "title" to title.take(80),
                        "body" to body.take(240),
                        "targetId" to targetId.take(128),
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$recipientId/notifications")
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "notifications/$notificationId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("notifications").document(notificationId)
                .update("read", true).await()
        }

    // --- PAYMENTS & REPORTS ---
    suspend fun submitManualPayment(
        proBusinessName: String,
        planType: String,
        amountKz: Long,
        referenceCode: String,
        proofNote: String,
        proofUri: String = "",
        targetPostId: String = ""
    ): Result<Unit> = runMutation(OperationType.CREATE, "payments") {
        val uid = requireUserId()
        val refCode = referenceCode.trim()
        require(refCode.length in 3..80) { "Indica o código ou referência do comprovativo." }
        val doc = db.collection("payments").document()
        val payload = mutableMapOf<String, Any>(
            "proId" to uid,
            "proBusinessName" to proBusinessName.ifBlank { "Profissional" }.take(80),
            "planType" to planType,
            "amountKz" to amountKz,
            "referenceCode" to refCode,
            "proofNote" to proofNote.trim().take(400),
            "proofUri" to proofUri.take(1024),
            "status" to "pending",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (targetPostId.isNotBlank()) payload["targetPostId"] = targetPostId
        doc.set(payload).await()
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        reason: String
    ): Result<Unit> = runMutation(OperationType.CREATE, "reports") {
        val uid = requireUserId()
        require(reason.trim().length in 3..300) { "Descreve brevemente o motivo da denúncia." }
        db.collection("reports").document().set(
            mapOf(
                "reporterId" to uid,
                "targetType" to targetType,
                "targetId" to targetId,
                "reason" to reason.trim().take(300),
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- ADMIN ACTIONS ---
    suspend fun adminReviewPayment(
        payment: PaymentSubmission,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> = runMutation(OperationType.UPDATE, "payments/${payment.id}") {
        val adminUid = requireUserId()
        val newStatus = if (approve) "approved" else "rejected"
        db.collection("payments").document(payment.id).update(
            mapOf(
                "status" to newStatus,
                "adminNote" to adminNote.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (approve) {
            when (payment.planType) {
                "premium_monthly", "premium_annual" -> {
                    val subRef = db.collection("subscriptions").document(payment.proId)
                    val snap = subRef.get().await()
                    val label = if (payment.planType == "premium_annual") "12 meses" else "30 dias"
                    if (snap.exists()) {
                        subRef.update(
                            mapOf(
                                "plan" to payment.planType,
                                "status" to "active",
                                "expiresAtLabel" to label,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } else {
                        subRef.set(
                            mapOf(
                                "proId" to payment.proId,
                                "plan" to payment.planType,
                                "status" to "active",
                                "expiresAtLabel" to label,
                                "monthlyPostsUsed" to 0L,
                                "monthlyBookingsUsed" to 0L,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    val proRef = db.collection("professionalProfiles").document(payment.proId)
                    if (proRef.get().await().exists()) {
                        proRef.update(
                            mapOf(
                                "premiumActive" to true,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                "promo_highlight" -> {
                    if (payment.targetPostId.isNotBlank()) {
                        db.collection("posts").document(payment.targetPostId).update(
                            mapOf("sponsored" to true, "updatedAt" to FieldValue.serverTimestamp())
                        ).await()
                    } else {
                        val proRef = db.collection("professionalProfiles").document(payment.proId)
                        if (proRef.get().await().exists()) {
                            proRef.update(mapOf("featuredActive" to true, "updatedAt" to FieldValue.serverTimestamp())).await()
                        }
                    }
                }
            }
        }

        sendNotification(
            recipientId = payment.proId,
            type = "payment",
            title = if (approve) "Pagamento aprovado" else "Pagamento recusado",
            body = if (approve) {
                "O teu ${payment.planLabel} foi ativado com sucesso."
            } else {
                "O comprovativo (${payment.referenceCode}) foi recusado. ${adminNote.take(100)}"
            },
            targetId = payment.id
        )
        writeAuditLog(adminUid, if (approve) "APPROVE_PAYMENT" else "REJECT_PAYMENT", "payment", payment.id, payment.referenceCode)
    }

    suspend fun adminSetUserStatus(userId: String, suspend: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/$userId") {
            val adminUid = requireUserId()
            val status = if (suspend) "suspended" else "active"
            db.collection("users").document(userId).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            writeAuditLog(adminUid, if (suspend) "SUSPEND_USER" else "REACTIVATE_USER", "user", userId, status)
        }

    suspend fun adminModeratePost(postId: String, visibility: String, reportId: String?): Result<Unit> =
        runMutation(OperationType.UPDATE, "posts/$postId") {
            val adminUid = requireUserId()
            db.collection("posts").document(postId).update(
                mapOf("visibility" to visibility, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            if (!reportId.isNullOrBlank()) {
                db.collection("reports").document(reportId).update(
                    mapOf(
                        "status" to "resolved",
                        "decisionNote" to "Publicação alterada para $visibility",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLog(adminUid, "MODERATE_POST", "post", postId, visibility)
        }

    suspend fun adminDismissReport(reportId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "reports/$reportId") {
            val adminUid = requireUserId()
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to "dismissed",
                    "decisionNote" to "Denúncia arquivada sem violação",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(adminUid, "DISMISS_REPORT", "report", reportId, "dismissed")
        }

    suspend fun adminUpdateSettings(settings: PlatformSettings): Result<Unit> =
        runMutation(OperationType.WRITE, "settings/platform_config") {
            val adminUid = requireUserId()
            db.collection("settings").document("platform_config").set(
                mapOf(
                    "platformName" to settings.platformName.trim().take(60),
                    "slogan" to settings.slogan.trim().take(120),
                    "premiumMonthlyKz" to settings.premiumMonthlyKz,
                    "premiumAnnualKz" to settings.premiumAnnualKz,
                    "highlightWeeklyKz" to settings.highlightWeeklyKz,
                    "bannerMonthlyKz" to settings.bannerMonthlyKz,
                    "freeMonthlyPosts" to settings.freeMonthlyPosts,
                    "freeMaxPhotos" to settings.freeMaxPhotos,
                    "freeMonthlyBookings" to settings.freeMonthlyBookings,
                    "premiumMaxPhotos" to settings.premiumMaxPhotos,
                    "paymentInstructions" to settings.paymentInstructions.trim().take(500),
                    "cancellationRules" to settings.cancellationRules.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(adminUid, "UPDATE_SETTINGS", "settings", "platform_config", "Updated prices & config")
        }

    private suspend fun writeAuditLog(
        adminId: String,
        action: String,
        targetType: String,
        targetId: String,
        details: String
    ) {
        try {
            db.collection("auditLogs").document().set(
                mapOf(
                    "adminId" to adminId,
                    "action" to action.take(80),
                    "targetType" to targetType.take(40),
                    "targetId" to targetId.take(128),
                    "details" to details.take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "auditLogs")
        }
    }

    private suspend fun <T> runMutation(
        op: OperationType,
        path: String,
        block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
