package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun BookingFlowScreen(
    pro: ProfessionalProfile,
    services: List<BeautyService>,
    initialService: BeautyService?,
    existingBookings: List<Booking>,
    computeSlots: (ProfessionalProfile, Long, String, List<Booking>) -> List<String>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onConfirm: (service: BeautyService, dateKey: String, timeSlot: String, locationType: String, notes: String) -> Unit
) {
    var step by remember { mutableIntStateOf(if (initialService != null) 2 else 1) } // 1..5
    var selectedService by remember { mutableStateOf(initialService ?: services.firstOrNull()) }

    val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val monthFmt = remember { SimpleDateFormat("MMMM yyyy", Locale("pt", "AO")) }
    val todayCal = remember { Calendar.getInstance() }
    val todayKey = remember { sdf.format(todayCal.time) }

    var selectedDateKey by remember { mutableStateOf(todayKey) }
    var selectedSlot by remember { mutableStateOf("") }
    var locationType by remember {
        mutableStateOf(if (pro.serviceMode == "home") "home" else "salon")
    }
    var notes by remember { mutableStateOf("") }

    BackHandler {
        if (step > 1) step -= 1 else onBack()
    }

    val availableSlots = remember(pro, selectedService, selectedDateKey, existingBookings) {
        val srv = selectedService ?: return@remember emptyList()
        computeSlots(pro, srv.durationMinutes, selectedDateKey, existingBookings)
    }

    val upcomingDays = remember {
        (0..20).map { offset ->
            Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        CompactTopBar(
            title = "Agendamento",
            onBack = { if (step > 1) step -= 1 else onBack() }
        )

        // 5-Step stepper matching mockup
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("Serviço", "Data", "Horário", "Resumo", "Confirmar").forEachIndexed { idx, label ->
                val num = idx + 1
                val active = step == num
                val done = step > num
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    active -> TgBurgundy
                                    done -> TgBurgundySoft
                                    else -> TgWhite
                                }
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (active || done) TgBurgundy else TgBorder,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$num",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                active -> TgWhite
                                done -> TgBurgundy
                                else -> TgTextSecondary
                            }
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (active) TgBurgundy else TgTextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            // Selected service header card
            selectedService?.let { srv ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BundleImage(
                            source = srv.photoUrl.ifBlank { "drawable:img_work_manicure" },
                            contentDescription = srv.name,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(srv.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = KzFormatter.format(srv.priceKz),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text("${srv.durationMinutes} min • ${pro.businessName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            when (step) {
                // Step 1: Escolher serviço
                1 -> {
                    Text("Escolhe o serviço", style = MaterialTheme.typography.titleMedium)
                    if (services.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Outlined.ContentCut,
                            title = "Sem serviços disponíveis",
                            subtitle = "Este profissional ainda não configurou serviços."
                        )
                    } else {
                        services.forEach { srv ->
                            val selected = selectedService?.id == srv.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(if (selected) 1.5.dp else 1.2.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedService = srv; selectedSlot = "" }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(srv.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${srv.durationMinutes} min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        KzFormatter.format(srv.priceKz),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Step 2: Escolher data (minimalist calendar grid)
                2 -> {
                    Text("Escolhe a data", style = MaterialTheme.typography.titleMedium)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = monthFmt.format(todayCal.time).replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(Icons.Outlined.CalendarMonth, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            upcomingDays.chunked(7).forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    week.forEach { dayCal ->
                                        val key = sdf.format(dayCal.time)
                                        val dayNum = dayCal.get(Calendar.DAY_OF_MONTH)
                                        val selected = key == selectedDateKey
                                        val blocked = pro.blockedDates.contains(key)
                                        val shortDay = when (dayCal.get(Calendar.DAY_OF_WEEK)) {
                                            Calendar.MONDAY -> "Seg"
                                            Calendar.TUESDAY -> "Ter"
                                            Calendar.WEDNESDAY -> "Qua"
                                            Calendar.THURSDAY -> "Qui"
                                            Calendar.FRIDAY -> "Sex"
                                            Calendar.SATURDAY -> "Sáb"
                                            else -> "Dom"
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (selected) TgBurgundy else Color.Transparent)
                                                .clickable(enabled = !blocked) {
                                                    selectedDateKey = key
                                                    selectedSlot = ""
                                                }
                                                .padding(vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = shortDay,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = when {
                                                    selected -> TgWhite.copy(alpha = 0.85f)
                                                    blocked -> TgBorder
                                                    else -> TgTextSecondary
                                                }
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = when {
                                                    selected -> TgWhite
                                                    blocked -> TgBorder
                                                    else -> TgTextPrimary
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 3: Horários disponíveis
                3 -> {
                    Text("Horários disponíveis", style = MaterialTheme.typography.titleMedium)
                    Text("Data selecionada: $selectedDateKey", style = MaterialTheme.typography.bodySmall, color = TgTextSecondary)
                    if (availableSlots.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Outlined.EventBusy,
                            title = "Sem horários livres neste dia",
                            subtitle = "Escolhe outra data para consultar disponibilidade.",
                            actionText = "Alterar data",
                            onAction = { step = 2 }
                        )
                    } else {
                        availableSlots.chunked(3).forEach { rowSlots ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowSlots.forEach { slot ->
                                    val sel = slot == selectedSlot
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (sel) TgBurgundy else TgWhite,
                                        border = BorderStroke(1.dp, if (sel) TgBurgundy else TgBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clickable { selectedSlot = slot }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = slot,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (sel) TgWhite else TgTextPrimary,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                                repeat(3 - rowSlots.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }

                // Step 4: Resumo
                4 -> {
                    Text("Resumo da marcação", style = MaterialTheme.typography.titleMedium)
                    if (pro.serviceMode == "both") {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TgFilterChip("No estabelecimento", locationType == "salon") { locationType = "salon" }
                            TgFilterChip("Ao domicílio", locationType == "home") { locationType = "home" }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SummaryLine("Profissional", pro.businessName)
                            SummaryLine("Serviço", selectedService?.name.orEmpty())
                            SummaryLine("Data", selectedDateKey)
                            SummaryLine("Hora", selectedSlot)
                            SummaryLine("Duração", "${selectedService?.durationMinutes ?: 0} min")
                            SummaryLine("Local", if (locationType == "home") "Ao domicílio" else pro.locationDisplay)
                            SummaryLine("Pagamento", "Direto ao profissional")
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total estimado", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    KzFormatter.format(selectedService?.priceKz ?: 0L),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TgGold
                                )
                            }
                        }
                    }
                    TgTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = "Observações (opcional)",
                        singleLine = false,
                        minLines = 2
                    )
                }

                // Step 5: Confirmar
                5 -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = TgBurgundySoft,
                        border = BorderStroke(1.dp, TgBurgundy.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.EventAvailable, null, tint = TgBurgundy, modifier = Modifier.size(36.dp))
                            Text("Pronto para confirmar!", style = MaterialTheme.typography.titleMedium, color = TgBurgundyDark)
                            Text(
                                text = "O pedido ficará pendente até confirmação do profissional. O pagamento é efectuado diretamente no atendimento.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TgTextPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            val canAdvance = when (step) {
                1 -> selectedService != null
                2 -> selectedDateKey.isNotBlank()
                3 -> selectedSlot.isNotBlank()
                4 -> true
                else -> selectedService != null && selectedSlot.isNotBlank()
            }
            PrimaryButton(
                text = if (step < 5) "Próximo" else "Confirmar marcação",
                loading = isBusy,
                enabled = canAdvance,
                onClick = {
                    if (step < 5) {
                        step += 1
                    } else {
                        selectedService?.let { srv ->
                            onConfirm(srv, selectedDateKey, selectedSlot, locationType, notes)
                        }
                    }
                },
                testTag = "booking_next_confirm_button",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TgTextSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = TgTextPrimary)
    }
}
