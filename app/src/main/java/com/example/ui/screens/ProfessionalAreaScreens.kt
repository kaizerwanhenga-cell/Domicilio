package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProDashboardScreen(
    proProfile: ProfessionalProfile?,
    bookingsState: UiState<List<Booking>>,
    myPosts: List<WorkPost>,
    subscription: SubscriptionRecord?,
    currentUserId: String,
    onOpenSetup: () -> Unit,
    onOpenServices: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenPublish: () -> Unit,
    onOpenPlans: () -> Unit,
    onOpenAllBookings: () -> Unit,
    onOpenMyProfile: () -> Unit
) {
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val proBookings = (bookingsState as? UiState.Success)?.data.orEmpty()
        .filter { it.proId == currentUserId }

    val todayCount = proBookings.count { it.dateKey == todayKey && it.statusEnum != BookingStatus.CANCELLED && it.statusEnum != BookingStatus.REFUSED }
    val pendingCount = proBookings.count { it.statusEnum == BookingStatus.PENDING }
    val completedBookings = proBookings.filter { it.statusEnum == BookingStatus.COMPLETED }
    val estimatedRevenue = completedBookings.sumOf { it.priceKz }
    val upcoming = proBookings.filter { it.statusEnum == BookingStatus.PENDING || it.statusEnum == BookingStatus.CONFIRMED }.take(5)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        CompactTopBar(
            title = "Meu Painel",
            actions = {
                if (proProfile != null) {
                    Box(modifier = Modifier.padding(end = 8.dp).clickable { onOpenMyProfile() }) {
                        ProfileAvatar(proProfile.photoUrl, proProfile.businessName, size = 34.dp)
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (proProfile == null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Configura o teu perfil profissional", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(
                                "Adiciona o teu nome comercial, categorias, horários e localização para começar a publicar trabalhos e receber marcações.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            PrimaryButton(
                                text = "Configurar agora",
                                onClick = onOpenSetup,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 2x2 Compact KPI grid matching mockup
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardKpiCard(
                        icon = Icons.Outlined.CalendarToday,
                        iconTint = MaterialTheme.colorScheme.primary,
                        value = "$todayCount",
                        label = "Marcações hoje",
                        modifier = Modifier.weight(1f)
                    )
                    DashboardKpiCard(
                        icon = Icons.Outlined.HourglassEmpty,
                        iconTint = TgWarning,
                        value = "$pendingCount",
                        label = "Pendentes",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardKpiCard(
                        icon = Icons.Outlined.CheckCircleOutline,
                        iconTint = TgSuccess,
                        value = "${completedBookings.size}",
                        label = "Concluídas",
                        modifier = Modifier.weight(1f)
                    )
                    DashboardKpiCard(
                        icon = Icons.Outlined.Payments,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        value = KzFormatter.format(estimatedRevenue),
                        label = "Receita estimada",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "A receita estimada é calculada com base nos serviços concluídos (pagamento direto ao profissional).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Quick management shortcuts
            item {
                Text("Gestão rápida", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickActionTile("Serviços", Icons.Outlined.ContentCut, onOpenServices, Modifier.weight(1f))
                        QuickActionTile("Horários", Icons.Outlined.Schedule, onOpenSchedule, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickActionTile("Publicar", Icons.Outlined.AddPhotoAlternate, onOpenPublish, Modifier.weight(1f))
                        QuickActionTile(
                            label = if (subscription?.premiumEnabled == true) "Premium ativo" else "Planos Premium",
                            icon = Icons.Outlined.WorkspacePremium,
                            onClick = onOpenPlans,
                            modifier = Modifier.weight(1f),
                            accentColor = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            // Upcoming bookings list matching mockup
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Próximas marcações", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = onOpenAllBookings, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Ver todas", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (upcoming.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Sem marcações pendentes ou confirmadas de momento.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(upcoming, key = { it.id }) { b ->
                    val (bg, fg) = if (b.statusEnum == BookingStatus.CONFIRMED) TgSuccessSoft to TgSuccess else TgWarningSoft to TgWarning
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenAllBookings() }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ProfileAvatar("", b.clientName, size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.clientName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text("${b.serviceName} • ${b.dateKey} ${b.timeSlot}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(b.statusEnum.label, bg, fg)
                        }
                    }
                }
            }

            // Summary of followers & views
            if (proProfile != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            MiniStat("${proProfile.followerCount}", "Seguidores")
                            MiniStat("${myPosts.size}", "Publicações")
                            MiniStat("${myPosts.sumOf { it.likeCount }}", "Gostos")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardKpiCard(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.3.dp, accentColor.copy(alpha = 0.45f)),
        shadowElevation = 1.dp,
        modifier = modifier
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}

@Composable
private fun MiniStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ProSetupScreen(
    existingProfile: ProfessionalProfile?,
    defaultName: String,
    defaultPhoto: String,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSave: (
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
        whatsapp: String,
        showContact: Boolean,
        workDays: List<String>,
        openTime: String,
        closeTime: String,
        breakStart: String,
        breakEnd: String,
        blockedDates: List<String>
    ) -> Unit
) {
    BackHandler(onBack = onBack)
    var fullName by remember { mutableStateOf(existingProfile?.fullName ?: defaultName) }
    var businessName by remember { mutableStateOf(existingProfile?.businessName.orEmpty()) }
    var bio by remember { mutableStateOf(existingProfile?.bio.orEmpty()) }
    var selectedCategories by remember {
        mutableStateOf(existingProfile?.categories?.toSet() ?: setOf("MANICURE"))
    }
    var province by remember { mutableStateOf(existingProfile?.province ?: "Luanda") }
    var municipality by remember { mutableStateOf(existingProfile?.municipality ?: "Luanda") }
    var neighborhood by remember { mutableStateOf(existingProfile?.neighborhood.orEmpty()) }
    var addressLabel by remember { mutableStateOf(existingProfile?.addressLabel.orEmpty()) }
    var serviceMode by remember { mutableStateOf(existingProfile?.serviceMode ?: "salon") }
    var whatsapp by remember { mutableStateOf(existingProfile?.whatsappNumber.orEmpty()) }
    var showContact by remember { mutableStateOf(existingProfile?.showContact ?: false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        CompactTopBar(title = "Perfil profissional", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TgTextField(fullName, { fullName = it }, "Nome completo")
            TgTextField(businessName, { businessName = it }, "Nome comercial / Estúdio", placeholder = "Ex: Bela Unha Studio")
            TgTextField(bio, { bio = it }, "Biografia / Especialidades", singleLine = false, minLines = 3)

            Text("Categorias", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BeautyCategory.entries) { cat ->
                    val sel = cat.key in selectedCategories
                    TgFilterChip(cat.label, sel) {
                        selectedCategories = if (sel && selectedCategories.size > 1) {
                            selectedCategories - cat.key
                        } else {
                            selectedCategories + cat.key
                        }
                    }
                }
            }

            Text("Modalidade de atendimento", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TgFilterChip("Estabelecimento", serviceMode == "salon") { serviceMode = "salon" }
                TgFilterChip("Domicílio", serviceMode == "home") { serviceMode = "home" }
                TgFilterChip("Ambos", serviceMode == "both") { serviceMode = "both" }
            }

            TgTextField(province, { province = it }, "Província")
            TgTextField(municipality, { municipality = it }, "Município")
            TgTextField(neighborhood, { neighborhood = it }, "Bairro")
            TgTextField(addressLabel, { addressLabel = it }, "Referência de endereço (opcional)")
            TgTextField(whatsapp, { whatsapp = it }, "WhatsApp (opcional)", placeholder = "+244 923 000 000")

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = showContact,
                    onCheckedChange = { showContact = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = TgWhite, checkedTrackColor = TgBurgundy)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Autorizar exibição do botão de WhatsApp no meu perfil público",
                    style = MaterialTheme.typography.bodySmall,
                    color = TgTextPrimary
                )
            }
        }

        Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            PrimaryButton(
                text = "Guardar perfil profissional",
                loading = isBusy,
                enabled = businessName.trim().length >= 2 && fullName.trim().length >= 2,
                onClick = {
                    onSave(
                        fullName, businessName, bio,
                        existingProfile?.photoUrl.ifNullOrBlank(defaultPhoto),
                        existingProfile?.coverUrl.ifNullOrBlank("drawable:img_hero_salon"),
                        selectedCategories.toList(),
                        province, municipality, neighborhood, serviceMode, addressLabel,
                        whatsapp, showContact,
                        existingProfile?.workDays ?: listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb"),
                        existingProfile?.openTime ?: "09:00",
                        existingProfile?.closeTime ?: "19:00",
                        existingProfile?.breakStart ?: "13:00",
                        existingProfile?.breakEnd ?: "14:00",
                        existingProfile?.blockedDates ?: emptyList()
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun String?.ifNullOrBlank(fallback: String): String = if (this.isNullOrBlank()) fallback else this

@Composable
fun ManageServicesScreen(
    services: List<BeautyService>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveService: (id: String?, category: BeautyCategory, name: String, desc: String, priceKz: Long, duration: Long, active: Boolean) -> Unit,
    onDeleteService: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    var editing by remember { mutableStateOf<BeautyService?>(null) }
    var creatingNew by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        CompactTopBar(
            title = "Gestão de serviços",
            onBack = onBack,
            actions = {
                IconButton(onClick = { editing = null; creatingNew = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Novo serviço", tint = TgBurgundy)
                }
            }
        )

        if (services.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.ContentCut,
                title = "Sem serviços registados",
                subtitle = "Adiciona os serviços que prestas com preço em Kz e duração.",
                actionText = "Adicionar serviço",
                onAction = { editing = null; creatingNew = true }
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(services, key = { it.id }) { srv ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(srv.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    if (!srv.active) StatusPill("Inativo", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    "${BeautyCategory.fromKey(srv.category).label} • ${srv.durationMinutes} min",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    KzFormatter.format(srv.priceKz),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            IconButton(onClick = { editing = srv; creatingNew = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Editar serviço", tint = MaterialTheme.colorScheme.onSurface)
                            }
                            IconButton(onClick = { onDeleteService(srv.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar serviço", tint = TgError)
                            }
                        }
                    }
                }
            }
        }
    }

    if (creatingNew) {
        ServiceEditorDialog(
            initial = editing,
            isBusy = isBusy,
            onDismiss = { creatingNew = false; editing = null },
            onSave = { cat, name, desc, price, duration, active ->
                onSaveService(editing?.id, cat, name, desc, price, duration, active)
                creatingNew = false
                editing = null
            }
        )
    }
}

@Composable
private fun ServiceEditorDialog(
    initial: BeautyService?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (BeautyCategory, String, String, Long, Long, Boolean) -> Unit
) {
    var category by remember { mutableStateOf(BeautyCategory.fromKey(initial?.category)) }
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var priceText by remember { mutableStateOf(initial?.priceKz?.toString() ?: "5000") }
    var durationText by remember { mutableStateOf(initial?.durationMinutes?.toString() ?: "60") }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (initial == null) "Novo serviço" else "Editar serviço") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BeautyCategory.entries) { cat ->
                        TgFilterChip(cat.label, cat == category) { category = cat }
                    }
                }
                TgTextField(name, { name = it }, "Nome do serviço", placeholder = "Ex: Unhas de gel")
                TgTextField(description, { description = it }, "Descrição (opcional)", singleLine = false, minLines = 2)
                TgTextField(priceText, { priceText = it.filter { ch -> ch.isDigit() } }, "Preço (Kz)")
                TgTextField(durationText, { durationText = it.filter { ch -> ch.isDigit() } }, "Duração (min)")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = active, onCheckedChange = { active = it })
                    Spacer(Modifier.width(8.dp))
                    Text("Serviço ativo", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isBusy && name.trim().length >= 2 && (priceText.toLongOrNull() ?: -1L) >= 0L,
                onClick = {
                    onSave(
                        category,
                        name,
                        description,
                        priceText.toLongOrNull() ?: 0L,
                        (durationText.toLongOrNull() ?: 60L).coerceIn(10L, 600L),
                        active
                    )
                }
            ) { Text("Guardar", color = TgBurgundy) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = TgTextSecondary) }
        }
    )
}

@Composable
fun ScheduleManagementScreen(
    proProfile: ProfessionalProfile,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveSchedule: (workDays: List<String>, open: String, close: String, breakStart: String, breakEnd: String, blockedDates: List<String>) -> Unit
) {
    BackHandler(onBack = onBack)
    var workDays by remember { mutableStateOf(proProfile.workDays.toSet()) }
    var openTime by remember { mutableStateOf(proProfile.openTime) }
    var closeTime by remember { mutableStateOf(proProfile.closeTime) }
    var breakStart by remember { mutableStateOf(proProfile.breakStart) }
    var breakEnd by remember { mutableStateOf(proProfile.breakEnd) }
    var newBlockDate by remember { mutableStateOf("") }
    var blockedDates by remember { mutableStateOf(proProfile.blockedDates) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        CompactTopBar(title = "Gestão de horários", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Dias de funcionamento", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AngolaLocations.weekDaysOrdered) { d ->
                    val sel = d in workDays
                    TgFilterChip(d, sel) {
                        workDays = if (sel && workDays.size > 1) workDays - d else workDays + d
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TgTextField(openTime, { openTime = it }, "Abertura (HH:mm)", modifier = Modifier.weight(1f))
                TgTextField(closeTime, { closeTime = it }, "Fecho (HH:mm)", modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TgTextField(breakStart, { breakStart = it }, "Início intervalo", modifier = Modifier.weight(1f))
                TgTextField(breakEnd, { breakEnd = it }, "Fim intervalo", modifier = Modifier.weight(1f))
            }

            Text("Bloquear data específica", style = MaterialTheme.typography.titleSmall)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TgTextField(newBlockDate, { newBlockDate = it }, "AAAA-MM-DD", placeholder = "Ex: 2026-12-31", modifier = Modifier.weight(1f))
                PrimaryButton(
                    text = "Bloquear",
                    enabled = Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(newBlockDate.trim()),
                    onClick = {
                        blockedDates = (blockedDates + newBlockDate.trim()).distinct()
                        newBlockDate = ""
                    }
                )
            }
            if (blockedDates.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(blockedDates) { d ->
                        InputChip(
                            selected = true,
                            onClick = { blockedDates = blockedDates - d },
                            label = { Text(d) },
                            trailingIcon = { Icon(Icons.Outlined.Close, null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            PrimaryButton(
                text = "Guardar horários",
                loading = isBusy,
                onClick = { onSaveSchedule(workDays.toList(), openTime, closeTime, breakStart, breakEnd, blockedDates) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun PublishPostScreen(
    proProfile: ProfessionalProfile?,
    services: List<BeautyService>,
    subscription: SubscriptionRecord?,
    settings: PlatformSettings,
    myPostCountThisMonth: Int,
    isBusy: Boolean,
    onBack: () -> Unit,
    onNeedSetup: () -> Unit,
    onOpenPlans: () -> Unit,
    onPublish: (category: BeautyCategory, caption: String, imageUrls: List<String>, service: BeautyService?, priceKz: Long, location: String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val isPremium = subscription?.premiumEnabled == true
    // Cap at 4 compressed photos per post so every Firestore document stays well under 1 MB.
    val maxPhotos = minOf(
        if (isPremium) settings.premiumMaxPhotos.toInt() else settings.freeMaxPhotos.toInt(),
        4
    ).coerceAtLeast(1)
    val monthlyLimitReached = !isPremium && myPostCountThisMonth >= settings.freeMonthlyPosts

    var category by remember { mutableStateOf(BeautyCategory.fromKey(proProfile?.categories?.firstOrNull())) }
    var caption by remember { mutableStateOf("") }
    var selectedService by remember { mutableStateOf<BeautyService?>(services.firstOrNull()) }
    var priceText by remember { mutableStateOf(services.firstOrNull()?.priceKz?.toString().orEmpty()) }
    var location by remember { mutableStateOf(proProfile?.locationDisplay ?: "Luanda") }
    var selectedPhotos by remember { mutableStateOf<List<String>>(emptyList()) }
    var isEncodingPhotos by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = maxPhotos.coerceIn(2, 4))
    ) { uris ->
        if (uris.isNotEmpty()) {
            photoError = null
            isEncodingPhotos = true
            scope.launch {
                val encoded = uris.take(maxPhotos).mapNotNull { uri ->
                    encodePickedImageForFirestore(context, uri)
                }
                isEncodingPhotos = false
                if (encoded.isEmpty()) {
                    photoError = "Não foi possível processar a imagem selecionada."
                } else {
                    selectedPhotos = encoded
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        CompactTopBar(title = "Publicar trabalho", onBack = onBack)

        if (proProfile == null) {
            EmptyStateView(
                icon = Icons.Outlined.Storefront,
                title = "Apenas profissionais podem publicar",
                subtitle = "Para partilhar fotografias de trabalhos já realizados, configura primeiro o teu perfil profissional.",
                actionText = "Configurar perfil profissional",
                onAction = onNeedSetup
            )
            return@Column
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (monthlyLimitReached) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, TgGoldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Limite mensal atingido", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "O plano gratuito permite até ${settings.freeMonthlyPosts} publicações/mês. Passa para Premium para publicações ilimitadas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        PrimaryButton("Ver planos Premium", onOpenPlans, containerColor = TgGold, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            Text(
                text = "Imagem do trabalho realizado (${selectedPhotos.size}/$maxPhotos)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            SecondaryButton(
                text = if (isEncodingPhotos) "A preparar imagem..." else "Escolher fotos da galeria",
                icon = Icons.Outlined.AddPhotoAlternate,
                enabled = !isEncodingPhotos,
                onClick = {
                    pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "publish_pick_photos_button"
            )
            if (isEncodingPhotos) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "A otimizar fotografia para publicação...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            photoError?.let { msg ->
                Text(msg, style = MaterialTheme.typography.bodySmall, color = TgError)
            }
            if (selectedPhotos.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(selectedPhotos) { imgData ->
                        Box {
                            BundleImage(
                                source = imgData,
                                contentDescription = "Foto selecionada",
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            IconButton(
                                onClick = { selectedPhotos = selectedPhotos - imgData },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                            ) {
                                Icon(Icons.Outlined.Cancel, contentDescription = "Remover", tint = TgWhite)
                            }
                        }
                    }
                }
            }

            Text("Categoria", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BeautyCategory.entries) { cat ->
                    TgFilterChip(cat.label, cat == category) { category = cat }
                }
            }

            TgTextField(
                value = caption,
                onValueChange = { caption = it },
                label = "Descrição do trabalho realizado",
                placeholder = "Ex: Unhas de gel com acabamento natural...",
                singleLine = false,
                minLines = 3,
                testTag = "publish_caption_input"
            )

            if (services.isNotEmpty()) {
                Text("Serviço associado (opcional)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        TgFilterChip("Nenhum", selectedService == null) { selectedService = null }
                    }
                    items(services, key = { it.id }) { srv ->
                        TgFilterChip(srv.name, selectedService?.id == srv.id) {
                            selectedService = srv
                            priceText = srv.priceKz.toString()
                        }
                    }
                }
            }

            TgTextField(priceText, { priceText = it.filter { ch -> ch.isDigit() } }, "Preço em Kz (opcional)")
            TgTextField(location, { location = it }, "Localização")
        }

        Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            PrimaryButton(
                text = "Publicar trabalho",
                loading = isBusy,
                enabled = !monthlyLimitReached && !isEncodingPhotos && caption.trim().isNotEmpty() && selectedPhotos.isNotEmpty(),
                onClick = {
                    onPublish(
                        category,
                        caption,
                        selectedPhotos,
                        selectedService,
                        priceText.toLongOrNull() ?: 0L,
                        location
                    )
                },
                testTag = "publish_submit_button",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
