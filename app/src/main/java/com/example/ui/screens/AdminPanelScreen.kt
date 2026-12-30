package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun AdminPanelScreen(
    isAdmin: Boolean,
    users: List<UserAccount>,
    payments: List<PaymentSubmission>,
    reports: List<ReportRecord>,
    auditLogs: List<AuditLog>,
    settings: PlatformSettings,
    isBusy: Boolean,
    onBack: () -> Unit,
    onReviewPayment: (PaymentSubmission, approve: Boolean, note: String) -> Unit,
    onSetUserStatus: (userId: String, suspend: Boolean) -> Unit,
    onModeratePost: (postId: String, visibility: String, reportId: String) -> Unit,
    onDismissReport: (reportId: String) -> Unit,
    onUpdateSettings: (PlatformSettings) -> Unit
) {
    BackHandler(onBack = onBack)

    if (!isAdmin) {
        Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).windowInsetsPadding(WindowInsets.statusBars)) {
            CompactTopBar("Painel Administrativo", onBack = onBack)
            EmptyStateView(
                icon = Icons.Outlined.Lock,
                title = "Acesso restrito",
                subtitle = "Apenas administradores autorizados podem aceder a esta área."
            )
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Pagamentos, 1=Utilizadores, 2=Moderação, 3=Config, 4=Auditoria
    val pendingPayments = payments.filter { it.status == "pending" || it.status == "in_review" }
    val approvedRevenue = payments.filter { it.status == "approved" }.sumOf { it.amountKz }
    val pendingReports = reports.filter { it.status == "pending" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        CompactTopBar(title = "Painel Administrativo", onBack = onBack)

        // Compact KPI Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminMiniStat("${users.size}", "Utilizadores", Modifier.weight(1f))
            AdminMiniStat("${pendingPayments.size}", "Pag. pend.", Modifier.weight(1f))
            AdminMiniStat("${pendingReports.size}", "Denúncias", Modifier.weight(1f))
            AdminMiniStat(KzFormatter.format(approvedRevenue), "Receita", Modifier.weight(1.3f))
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            edgePadding = 16.dp
        ) {
            listOf("Pagamentos", "Utilizadores", "Moderação", "Configurações", "Auditoria").forEachIndexed { idx, label ->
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

        when (selectedTab) {
            // Pagamentos
            0 -> {
                if (payments.isEmpty()) {
                    EmptyStateView(Icons.Outlined.Payments, "Sem pagamentos registados", "Os comprovativos enviados aparecerão aqui.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(payments, key = { it.id }) { p ->
                            val (bg, fg) = when (p.status) {
                                "approved" -> TgSuccessSoft to TgSuccess
                                "rejected" -> TgErrorSoft to TgError
                                else -> TgWarningSoft to TgWarning
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(p.proBusinessName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        StatusPill(p.statusLabel, bg, fg)
                                    }
                                    Text("${p.planLabel} • ${KzFormatter.format(p.amountKz)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                                    Text("Ref: ${p.referenceCode}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (p.proofNote.isNotBlank()) Text(p.proofNote, style = MaterialTheme.typography.bodySmall)
                                    if (p.status == "pending" || p.status == "in_review") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            PrimaryButton("Aprovar", { onReviewPayment(p, true, "Aprovado pelo admin.") }, modifier = Modifier.weight(1f))
                                            SecondaryButton("Recusar", { onReviewPayment(p, false, "Comprovativo inválido.") }, modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Utilizadores
            1 -> {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(users, key = { it.id }) { u ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ProfileAvatar(u.photoUrl, u.fullName, size = 40.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.fullName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${u.role} • ${u.province}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                val suspended = u.status == "suspended"
                                TextButton(onClick = { onSetUserStatus(u.userId.ifBlank { u.id }, !suspended) }) {
                                    Text(if (suspended) "Reativar" else "Suspender", color = if (suspended) TgSuccess else TgError)
                                }
                            }
                        }
                    }
                }
            }

            // Moderação
            2 -> {
                if (reports.isEmpty()) {
                    EmptyStateView(Icons.Outlined.Shield, "Sem denúncias pendentes", "A comunidade está em conformidade.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(reports, key = { it.id }) { r ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${r.targetType.uppercase()} • ${r.targetId.take(10)}", style = MaterialTheme.typography.titleSmall)
                                        StatusPill(r.status, TgWarningSoft, TgWarning)
                                    }
                                    Text(r.reason, style = MaterialTheme.typography.bodyMedium)
                                    if (r.status == "pending") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (r.targetType == "post") {
                                                PrimaryButton("Ocultar", { onModeratePost(r.targetId, "hidden", r.id) }, modifier = Modifier.weight(1f))
                                            }
                                            SecondaryButton("Arquivar", { onDismissReport(r.id) }, modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Configurações gerais
            3 -> {
                var monthly by remember(settings) { mutableStateOf(settings.premiumMonthlyKz.toString()) }
                var annual by remember(settings) { mutableStateOf(settings.premiumAnnualKz.toString()) }
                var freePosts by remember(settings) { mutableStateOf(settings.freeMonthlyPosts.toString()) }
                var freeBookings by remember(settings) { mutableStateOf(settings.freeMonthlyBookings.toString()) }
                var paymentInfo by remember(settings) { mutableStateOf(settings.paymentInstructions) }
                var cancelRules by remember(settings) { mutableStateOf(settings.cancellationRules) }

                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        TgTextField(monthly, { monthly = it.filter { c -> c.isDigit() } }, "Premium Mensal (Kz)")
                        Spacer(Modifier.height(8.dp))
                        TgTextField(annual, { annual = it.filter { c -> c.isDigit() } }, "Premium Anual (Kz)")
                        Spacer(Modifier.height(8.dp))
                        TgTextField(freePosts, { freePosts = it.filter { c -> c.isDigit() } }, "Limite publicações/mês (Gratuito)")
                        Spacer(Modifier.height(8.dp))
                        TgTextField(freeBookings, { freeBookings = it.filter { c -> c.isDigit() } }, "Limite marcações/mês (Gratuito)")
                        Spacer(Modifier.height(8.dp))
                        TgTextField(paymentInfo, { paymentInfo = it }, "Dados de pagamento manual", singleLine = false, minLines = 3)
                        Spacer(Modifier.height(8.dp))
                        TgTextField(cancelRules, { cancelRules = it }, "Regras de cancelamento", singleLine = false, minLines = 2)
                        Spacer(Modifier.height(14.dp))
                        PrimaryButton(
                            text = "Guardar configurações",
                            loading = isBusy,
                            onClick = {
                                onUpdateSettings(
                                    settings.copy(
                                        premiumMonthlyKz = monthly.toLongOrNull() ?: settings.premiumMonthlyKz,
                                        premiumAnnualKz = annual.toLongOrNull() ?: settings.premiumAnnualKz,
                                        freeMonthlyPosts = (freePosts.toLongOrNull() ?: settings.freeMonthlyPosts).coerceIn(1L, 500L),
                                        freeMonthlyBookings = (freeBookings.toLongOrNull() ?: settings.freeMonthlyBookings).coerceIn(1L, 1000L),
                                        paymentInstructions = paymentInfo,
                                        cancellationRules = cancelRules
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Auditoria
            4 -> {
                if (auditLogs.isEmpty()) {
                    EmptyStateView(Icons.Outlined.History, "Sem registos de auditoria", "As ações administrativas serão registadas aqui.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(auditLogs, key = { it.id }) { log ->
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(log.action, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                    Text("${log.targetType}: ${log.targetId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    if (log.details.isNotBlank()) Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
private fun AdminMiniStat(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
