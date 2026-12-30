package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale

enum class BeautyCategory(
    val key: String,
    val label: String,
    val suggestedServices: List<String>
) {
    MANICURE(
        key = "MANICURE",
        label = "Manicure",
        suggestedServices = listOf(
            "Manicure simples",
            "Unhas de gel",
            "Unhas acrílicas",
            "Verniz",
            "Decoração",
            "Manutenção",
            "Remoção"
        )
    ),
    PEDICURE(
        key = "PEDICURE",
        label = "Pedicure",
        suggestedServices = listOf(
            "Pedicure simples",
            "Pedicure de gel",
            "Tratamento dos pés",
            "Decoração",
            "Spa dos pés"
        )
    ),
    BARBEARIA(
        key = "BARBEARIA",
        label = "Barbearia",
        suggestedServices = listOf(
            "Corte de cabelo",
            "Corte degradê",
            "Corte e barba",
            "Barba",
            "Pintura",
            "Tratamento capilar"
        )
    ),
    CABELEIREIRA(
        key = "CABELEIREIRA",
        label = "Cabeleireira",
        suggestedServices = listOf(
            "Tranças",
            "Penteados",
            "Aplicação de lace",
            "Lavagem",
            "Alisamento",
            "Pintura",
            "Tratamento capilar"
        )
    );

    companion object {
        fun fromKey(raw: String?): BeautyCategory =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: MANICURE
    }
}

enum class BookingStatus(val key: String, val label: String) {
    PENDING("pending", "Pendente"),
    CONFIRMED("confirmed", "Confirmada"),
    COMPLETED("completed", "Concluída"),
    CANCELLED("cancelled", "Cancelada"),
    REFUSED("refused", "Recusada");

    companion object {
        fun fromKey(raw: String?): BookingStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

object AngolaLocations {
    val provinces: Map<String, List<String>> = linkedMapOf(
        "Luanda" to listOf("Belas", "Cacuaco", "Cazenga", "Icolo e Bengo", "Kilamba Kiaxi", "Luanda", "Quiçama", "Talatona", "Viana"),
        "Benguela" to listOf("Benguela", "Lobito", "Baía Farta", "Catumbela", "Cubal"),
        "Huíla" to listOf("Lubango", "Humpata", "Chibia", "Matala"),
        "Huambo" to listOf("Huambo", "Caála", "Bailundo"),
        "Cabinda" to listOf("Cabinda", "Cacongo", "Buco-Zau"),
        "Namibe" to listOf("Moçâmedes", "Tômbwa"),
        "Zaire" to listOf("Soyo", "Mbanza Kongo"),
        "Malanje" to listOf("Malanje", "Cacuso"),
        "Cuanza Sul" to listOf("Sumbe", "Porto Amboim")
    )

    val weekDaysOrdered = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
}

object KzFormatter {
    private val angolaLocale = Locale("pt", "AO")

    fun format(amount: Long): String {
        val nf = NumberFormat.getIntegerInstance(angolaLocale).apply { isGroupingUsed = true }
        val grouped = nf.format(amount).replace(',', '.').replace('\u00A0', '.')
        return "$grouped Kz"
    }

    fun format(amount: Int): String = format(amount.toLong())
}

object AdminConfig {
    const val VERIFIED_ADMIN_EMAIL = "kaizerwanhenga@gmail.com"
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "client",
    val status: String = "active",
    val photoUrl: String = "",
    val province: String = "Luanda",
    val municipality: String = "",
    val neighborhood: String = "",
    val notificationsEnabled: Boolean = true,
    val acceptedTerms: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProfessionalProfile(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val fullName: String = "",
    val businessName: String = "",
    val bio: String = "",
    val photoUrl: String = "",
    val coverUrl: String = "",
    val categories: List<String> = listOf("MANICURE"),
    val province: String = "Luanda",
    val municipality: String = "",
    val neighborhood: String = "",
    val serviceMode: String = "salon",
    val addressLabel: String = "",
    val whatsappNumber: String = "",
    val showContact: Boolean = false,
    val workDays: List<String> = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb"),
    val openTime: String = "09:00",
    val closeTime: String = "19:00",
    val breakStart: String = "13:00",
    val breakEnd: String = "14:00",
    val blockedDates: List<String> = emptyList(),
    val approvalStatus: String = "approved",
    val premiumActive: Boolean = false,
    val featuredActive: Boolean = false,
    val followerCount: Long = 0L,
    val postCount: Long = 0L,
    val ratingAvg: Double = 0.0,
    val ratingCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val locationDisplay: String
        get() = listOf(neighborhood, municipality, province)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
            .ifBlank { province }

    val serviceModeLabel: String
        get() = when (serviceMode) {
            "home" -> "Ao domicílio"
            "both" -> "No salão e ao domicílio"
            else -> "No estabelecimento"
        }
}

@Keep
@IgnoreExtraProperties
data class BeautyService(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val category: String = "MANICURE",
    val name: String = "",
    val description: String = "",
    val priceKz: Long = 0L,
    val durationMinutes: Long = 60L,
    val photoUrl: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val businessName: String = "",
    val authorPhotoUrl: String = "",
    val locationLabel: String = "",
    val category: String = "MANICURE",
    val caption: String = "",
    val imageUrls: List<String> = emptyList(),
    val serviceId: String = "",
    val serviceName: String = "",
    val priceKz: Long = 0L,
    val visibility: String = "public",
    val sponsored: Boolean = false,
    val highlighted: Boolean = false,
    val likeCount: Long = 0L,
    val commentCount: Long = 0L,
    val viewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String = "",
    val text: String = "",
    val replyToId: String = "",
    val status: String = "visible",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val proId: String = "",
    val proBusinessName: String = "",
    val participantUids: List<String> = emptyList(),
    val serviceId: String = "",
    val serviceName: String = "",
    val category: String = "MANICURE",
    val priceKz: Long = 0L,
    val durationMinutes: Long = 60L,
    val dateKey: String = "",
    val timeSlot: String = "",
    val locationType: String = "salon",
    val locationLabel: String = "",
    val paymentMethod: String = "Direto ao profissional",
    val notes: String = "",
    val status: String = "pending",
    val statusHistory: List<String> = emptyList(),
    val reviewed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: BookingStatus
        get() = BookingStatus.fromKey(status)
}

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val proId: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val proReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionRecord(
    @DocumentId val id: String = "",
    val proId: String = "",
    val plan: String = "free",
    val status: String = "active",
    val expiresAtLabel: String = "",
    val monthlyPostsUsed: Long = 0L,
    val monthlyBookingsUsed: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val premiumEnabled: Boolean
        get() = (plan == "premium_monthly" || plan == "premium_annual") && status == "active"

    val planLabel: String
        get() = when (plan) {
            "premium_monthly" -> "Premium Mensal"
            "premium_annual" -> "Premium Anual"
            else -> "Gratuito"
        }
}

@Keep
@IgnoreExtraProperties
data class PaymentSubmission(
    @DocumentId val id: String = "",
    val proId: String = "",
    val proBusinessName: String = "",
    val planType: String = "premium_monthly",
    val amountKz: Long = 1500L,
    val referenceCode: String = "",
    val proofNote: String = "",
    val proofUri: String = "",
    val targetPostId: String = "",
    val status: String = "pending",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val planLabel: String
        get() = when (planType) {
            "premium_annual" -> "Plano Premium Anual"
            "promo_highlight" -> "Destaque Semanal"
            "promo_banner" -> "Banner Mensal"
            else -> "Plano Premium Mensal"
        }

    val statusLabel: String
        get() = when (status) {
            "in_review" -> "Em análise"
            "approved" -> "Aprovado"
            "rejected" -> "Recusado"
            "expired" -> "Expirado"
            else -> "Pendente"
        }
}

@Keep
@IgnoreExtraProperties
data class Promotion(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val kind: String = "banner",
    val title: String = "",
    val subtitle: String = "",
    val targetId: String = "",
    val priceKz: Long = 0L,
    val durationDays: Long = 30L,
    val active: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val type: String = "booking_new",
    val title: String = "",
    val body: String = "",
    val targetId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReportRecord(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "post",
    val targetId: String = "",
    val reason: String = "",
    val status: String = "pending",
    val decisionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
    @DocumentId val id: String = "platform_config",
    val platformName: String = "Beleza Domicílio",
    val slogan: String = "O teu estilo, a tua escolha.",
    val premiumMonthlyKz: Long = 1500L,
    val premiumAnnualKz: Long = 12000L,
    val highlightWeeklyKz: Long = 1000L,
    val bannerMonthlyKz: Long = 5000L,
    val freeMonthlyPosts: Long = 10L,
    val freeMaxPhotos: Long = 3L,
    val freeMonthlyBookings: Long = 30L,
    val premiumMaxPhotos: Long = 10L,
    val paymentInstructions: String = "Os dados bancários para transferência manual serão definidos pelo administrador da plataforma.",
    val cancellationRules: String = "O cancelamento é permitido até 2 horas antes do horário marcado.",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RelationMarker(
    @DocumentId val id: String = "",
    val targetId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
