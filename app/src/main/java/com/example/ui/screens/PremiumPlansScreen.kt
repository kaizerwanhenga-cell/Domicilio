package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun PremiumPlansScreen(
    settings: PlatformSettings,
    subscription: SubscriptionRecord?,
    myPayments: List<PaymentSubmission>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmitPayment: (planType: String, amountKz: Long, refCode: String, note: String) -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedPlan by remember { mutableStateOf<Triple<String, String, Long>?>(null) } // key, title, amount
    var refCode by remember { mutableStateOf("") }
    var proofNote by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        CompactTopBar(title = "Planos Premium", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Mais visibilidade, mais organização.",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            if (subscription?.premiumEnabled == true) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TgSuccessSoft,
                    border = BorderStroke(1.dp, TgSuccess.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Check, null, tint = TgSuccess)
                        Text("Plano ativo: ${subscription.planLabel}", style = MaterialTheme.typography.titleSmall, color = TgSuccess)
                    }
                }
            }

            // Side-by-side comparison matching mockup
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PlanComparisonCard(
                    title = "Gratuito",
                    price = "0 Kz",
                    badge = null,
                    highlight = false,
                    features = listOf(
                        "Perfil profissional",
                        "Até ${settings.freeMonthlyPosts} publicações/mês",
                        "Até ${settings.freeMaxPhotos} fotos/publicação",
                        "Até ${settings.freeMonthlyBookings} marcações/mês",
                        "Receção de avaliações"
                    ),
                    modifier = Modifier.weight(1f)
                )
                PlanComparisonCard(
                    title = "Premium",
                    price = "${KzFormatter.format(settings.premiumMonthlyKz)}/mês",
                    badge = "Mais Popular",
                    highlight = true,
                    features = listOf(
                        "Publicações ilimitadas",
                        "Até ${settings.premiumMaxPhotos} fotos/publicação",
                        "Marcações ilimitadas",
                        "Selo Premium discreto",
                        "Estatísticas avançadas"
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            PrimaryButton(
                text = "Assinar Premium Mensal",
                onClick = {
                    selectedPlan = Triple("premium_monthly", "Plano Premium Mensal", settings.premiumMonthlyKz)
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "subscribe_monthly_button"
            )

            // Annual Plan card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Plano Anual", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "${KzFormatter.format(settings.premiumAnnualKz)}/ano",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    val saving = (settings.premiumMonthlyKz * 12) - settings.premiumAnnualKz
                    if (saving > 0) {
                        Text("Poupe ${KzFormatter.format(saving)} por ano", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.secondary)
                    }
                    Spacer(Modifier.height(4.dp))
                    SecondaryButton(
                        text = "Escolher Plano Anual",
                        onClick = {
                            selectedPlan = Triple("premium_annual", "Plano Premium Anual", settings.premiumAnnualKz)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Paid promotions
            Text("Promoções opcionais", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                PromoMiniCard(
                    title = "Destaque semanal",
                    price = KzFormatter.format(settings.highlightWeeklyKz),
                    onClick = {
                        selectedPlan = Triple("promo_highlight", "Destaque Semanal", settings.highlightWeeklyKz)
                    },
                    modifier = Modifier.weight(1f)
                )
                PromoMiniCard(
                    title = "Banner mensal",
                    price = KzFormatter.format(settings.bannerMonthlyKz),
                    onClick = {
                        selectedPlan = Triple("promo_banner", "Banner Mensal", settings.bannerMonthlyKz)
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Nota: os conteúdos promovidos são claramente identificados. A contratação de planos ou destaques não garante um número específico de clientes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Payment instructions info (admin-configured, no fake IBAN)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Pagamento manual", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text(settings.paymentInstructions, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // History of submissions
            if (myPayments.isNotEmpty()) {
                Text("Meus comprovativos", style = MaterialTheme.typography.titleMedium)
                myPayments.forEach { p ->
                    val (bg, fg) = when (p.status) {
                        "approved" -> TgSuccessSoft to TgSuccess
                        "rejected" -> TgErrorSoft to TgError
                        else -> TgWarningSoft to TgWarning
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.planLabel, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text("Ref: ${p.referenceCode} • ${KzFormatter.format(p.amountKz)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(p.statusLabel, bg, fg)
                        }
                    }
                }
            }
        }
    }

    selectedPlan?.let { (planKey, planTitle, amount) ->
        AlertDialog(
            onDismissRequest = { selectedPlan = null; refCode = ""; proofNote = "" },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(planTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Valor: ${KzFormatter.format(amount)}\n${settings.paymentInstructions}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TgTextField(
                        value = refCode,
                        onValueChange = { refCode = it },
                        label = "Referência / Nº do comprovativo"
                    )
                    TgTextField(
                        value = proofNote,
                        onValueChange = { proofNote = it },
                        label = "Observações (opcional)",
                        singleLine = false,
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isBusy && refCode.trim().length >= 3,
                    onClick = {
                        onSubmitPayment(planKey, amount, refCode, proofNote)
                        selectedPlan = null
                        refCode = ""
                        proofNote = ""
                    }
                ) { Text("Enviar comprovativo", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { selectedPlan = null; refCode = ""; proofNote = "" }) {
                    Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun PlanComparisonCard(
    title: String,
    price: String,
    badge: String?,
    highlight: Boolean,
    features: List<String>,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (highlight) 1.5.dp else 1.2.dp, if (highlight) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (badge != null) {
                StatusPill(badge, MaterialTheme.colorScheme.secondary, TgWhite)
            } else {
                Spacer(Modifier.height(20.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(price, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
            HorizontalDivider(color = if (highlight) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                features.forEach { feat ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = null,
                            tint = if (highlight) MaterialTheme.colorScheme.secondary else TgSuccess,
                            modifier = Modifier.size(15.dp).padding(top = 2.dp)
                        )
                        Text(feat, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun PromoMiniCard(title: String, price: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(price, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.secondary)
            TextButton(
                onClick = onClick,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Solicitar", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
