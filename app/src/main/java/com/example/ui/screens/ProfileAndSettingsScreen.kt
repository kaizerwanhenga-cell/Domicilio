package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun ProfileSettingsScreen(
    user: UserAccount?,
    email: String,
    photoUrl: String,
    isProMode: Boolean,
    isAdmin: Boolean,
    soundEnabled: Boolean,
    vibrationEnabled: Boolean,
    themeMode: AppThemeMode,
    isBusy: Boolean,
    onToggleProMode: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onUpdateProfile: (fullName: String, phone: String, province: String, municipality: String, neighborhood: String, notificationsEnabled: Boolean) -> Unit,
    onOpenSaved: () -> Unit,
    onOpenProSetup: () -> Unit,
    onOpenPlans: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenNotifications: () -> Unit,
    onDeleteAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    var showEdit by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var infoDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        CompactTopBar(title = "Perfil e definições")

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // User identity header card
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ProfileAvatar(photoUrl = user?.photoUrl?.ifBlank { photoUrl } ?: photoUrl, name = user?.fullName ?: "Utilizador", size = 60.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(user?.fullName?.ifBlank { "Utilizador" } ?: "Utilizador", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!user?.phone.isNullOrBlank()) {
                                Text(user?.phone.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                                StatusPill(
                                    label = if (isProMode) "Área Profissional" else "Área Cliente",
                                    backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                                if (isAdmin) StatusPill("Admin", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            }

            // Switch between Client / Professional mode
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Storefront, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Modo Profissional", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("Gerir painel, serviços e publicações", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = isProMode,
                            onCheckedChange = onToggleProMode,
                            colors = SwitchDefaults.colors(checkedThumbColor = TgWhite, checkedTrackColor = MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }

            // Theme selector (Sistema / Claro / Escuro)
            item {
                val feedback = LocalAppFeedback.current
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Tema da aplicação", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text("Escolhe entre claro, escuro ou automático do sistema", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val selected = mode == themeMode
                                Surface(
                                    onClick = {
                                        feedback.tap()
                                        onSelectThemeMode(mode)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("theme_option_${mode.key}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val icon = when (mode) {
                                            AppThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                                            AppThemeMode.LIGHT -> Icons.Outlined.LightMode
                                            AppThemeMode.DARK -> Icons.Outlined.DarkMode
                                        }
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = mode.label,
                                            tint = if (selected) TgWhite else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            color = if (selected) TgWhite else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingsRow(Icons.Outlined.Edit, "Editar perfil") { showEdit = true }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsRow(Icons.Outlined.BookmarkBorder, "Publicações guardadas", onClick = onOpenSaved)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsRow(Icons.Outlined.Storefront, "Perfil profissional / Salão", onClick = onOpenProSetup)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsRow(Icons.Outlined.WorkspacePremium, "Planos Premium", accentColor = MaterialTheme.colorScheme.secondary, onClick = onOpenPlans)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsRow(Icons.Outlined.Notifications, "Notificações", onClick = onOpenNotifications)
                        if (isAdmin) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            SettingsRow(Icons.Outlined.AdminPanelSettings, "Painel Administrativo", accentColor = MaterialTheme.colorScheme.primary, onClick = onOpenAdmin)
                        }
                    }
                }
            }

            // Sound and vibration preferences
            item {
                val feedback = LocalAppFeedback.current
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Sons da aplicação", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("Toques suaves, gostos e confirmações", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = soundEnabled,
                                onCheckedChange = { enabled ->
                                    onToggleSound(enabled)
                                    if (enabled) feedback.preview(sound = true, vibration = false)
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = TgWhite, checkedTrackColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.testTag("switch_sound_enabled")
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Vibration, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Vibração tátil", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("Resposta leve ao tocar e confirmar ações", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = vibrationEnabled,
                                onCheckedChange = { enabled ->
                                    onToggleVibration(enabled)
                                    if (enabled) feedback.preview(sound = false, vibration = true)
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = TgWhite, checkedTrackColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.testTag("switch_vibration_enabled")
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingsRow(Icons.Outlined.PrivacyTip, "Política de privacidade") {
                            infoDialog = "Política de Privacidade" to
                                "Os teus dados pessoais (nome, e-mail e telefone) são protegidos por regras de segurança e nunca são expostos publicamente sem a tua autorização explícita."
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsRow(Icons.Outlined.Description, "Termos de utilização") {
                            infoDialog = "Termos de Utilização" to
                                "Todas as publicações no Beleza Domicílio devem estar relacionadas com serviços profissionais de beleza. Apenas profissionais registados podem publicar trabalhos realizados."
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsRow(Icons.Outlined.HelpOutline, "Ajuda e suporte") {
                            infoDialog = "Ajuda e Suporte" to
                                "Para suporte comercial ou questões sobre pagamentos e planos Premium em Angola, utiliza o canal de suporte configurado pelo administrador da plataforma."
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsRow(Icons.Outlined.DeleteForever, "Eliminar conta", accentColor = TgError, onClick = { showDeleteConfirm = true })
                    }
                }
            }

            item {
                SecondaryButton(
                    text = "Terminar sessão",
                    icon = Icons.Outlined.Logout,
                    onClick = onSignOut,
                    testTag = "sign_out_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showEdit && user != null) {
        var name by remember { mutableStateOf(user.fullName) }
        var phone by remember { mutableStateOf(user.phone) }
        var province by remember { mutableStateOf(user.province) }
        var municipality by remember { mutableStateOf(user.municipality) }
        var neighborhood by remember { mutableStateOf(user.neighborhood) }
        var notifs by remember { mutableStateOf(user.notificationsEnabled) }

        AlertDialog(
            onDismissRequest = { showEdit = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Editar perfil") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TgTextField(name, { name = it }, "Nome completo")
                    TgTextField(phone, { phone = it }, "Telefone")
                    TgTextField(province, { province = it }, "Província")
                    TgTextField(municipality, { municipality = it }, "Município")
                    TgTextField(neighborhood, { neighborhood = it }, "Bairro")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = notifs, onCheckedChange = { notifs = it })
                        Spacer(Modifier.width(8.dp))
                        Text("Receber notificações", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isBusy && name.trim().length >= 2,
                    onClick = {
                        onUpdateProfile(name, phone, province, municipality, neighborhood, notifs)
                        showEdit = false
                    }
                ) { Text("Guardar", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { showEdit = false }) { Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Eliminar conta?") },
            text = { Text("Esta ação remove os teus dados de utilizador e termina a sessão. Queres continuar?") },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirm = false; onDeleteAccount() }) {
                    Text("Eliminar", color = TgError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    infoDialog?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { infoDialog = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(title) },
            text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { infoDialog = null }) { Text("Fechar", color = MaterialTheme.colorScheme.primary) }
            }
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    label: String,
    accentColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = accentColor,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
