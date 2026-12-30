package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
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
fun BookingsScreen(
    bookingsState: UiState<List<Booking>>,
    currentUserId: String,
    isProView: Boolean,
    onUpdateStatus: (Booking, BookingStatus) -> Unit,
    onSubmitReview: (Booking, Int, String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // Próximas, Pendentes, Concluídas, Canceladas
    var reviewTarget by remember { mutableStateOf<Booking?>(null) }
    var reviewStars by remember { mutableIntStateOf(5) }
    var reviewComment by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        CompactTopBar(title = if (isProView) "Agenda de marcações" else "Minhas marcações")

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            edgePadding = 16.dp
        ) {
            listOf("Próximas", "Pendentes", "Concluídas", "Canceladas").forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            title,
                            color = if (selectedTab == idx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selectedTab == idx) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                )
            }
        }

        when (bookingsState) {
            is UiState.Loading -> LoadingView()
            is UiState.Error -> ErrorStateView(bookingsState.message)
            is UiState.Success -> {
                val relevant = bookingsState.data.filter { b ->
                    val roleMatch = if (isProView) b.proId == currentUserId else b.clientId == currentUserId
                    val tabMatch = when (selectedTab) {
                        0 -> b.statusEnum == BookingStatus.CONFIRMED
                        1 -> b.statusEnum == BookingStatus.PENDING
                        2 -> b.statusEnum == BookingStatus.COMPLETED
                        else -> b.statusEnum == BookingStatus.CANCELLED || b.statusEnum == BookingStatus.REFUSED
                    }
                    roleMatch && tabMatch
                }

                if (relevant.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.CalendarMonth,
                        title = "Sem marcações aqui",
                        subtitle = if (isProView) "Os pedidos dos teus clientes aparecerão nesta lista." else "As tuas marcações aparecerão aqui assim que reservares um serviço."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(relevant, key = { it.id }) { booking ->
                            BookingCard(
                                booking = booking,
                                isProView = isProView,
                                onConfirm = { onUpdateStatus(booking, BookingStatus.CONFIRMED) },
                                onRefuse = { onUpdateStatus(booking, BookingStatus.REFUSED) },
                                onComplete = { onUpdateStatus(booking, BookingStatus.COMPLETED) },
                                onCancel = { onUpdateStatus(booking, BookingStatus.CANCELLED) },
                                onReview = { reviewTarget = booking; reviewStars = 5; reviewComment = "" }
                            )
                        }
                    }
                }
            }
        }
    }

    reviewTarget?.let { b ->
        AlertDialog(
            onDismissRequest = { reviewTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Avaliar atendimento") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(b.proBusinessName, style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { star ->
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "$star estrelas",
                                tint = if (star <= reviewStars) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clickable { reviewStars = star }
                            )
                        }
                    }
                    TgTextField(
                        value = reviewComment,
                        onValueChange = { reviewComment = it },
                        label = "Comentário (opcional)",
                        singleLine = false,
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSubmitReview(b, reviewStars, reviewComment)
                    reviewTarget = null
                }) { Text("Enviar", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { reviewTarget = null }) { Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        )
    }
}

@Composable
fun BookingCard(
    booking: Booking,
    isProView: Boolean,
    onConfirm: () -> Unit,
    onRefuse: () -> Unit,
    onComplete: () -> Unit,
    onCancel: () -> Unit,
    onReview: () -> Unit
) {
    val (bgColor, fgColor) = when (booking.statusEnum) {
        BookingStatus.CONFIRMED -> TgSuccessSoft to TgSuccess
        BookingStatus.COMPLETED -> TgInfoSoft to TgInfo
        BookingStatus.PENDING -> TgWarningSoft to TgWarning
        BookingStatus.CANCELLED, BookingStatus.REFUSED -> TgErrorSoft to TgError
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isProView) booking.clientName else booking.proBusinessName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = booking.serviceName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(booking.statusEnum.label, bgColor, fgColor)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("${booking.dateKey} • ${booking.timeSlot}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                Text("${booking.durationMinutes} min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(KzFormatter.format(booking.priceKz), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.secondary)
            }
            if (booking.notes.isNotBlank()) {
                Text("Nota: ${booking.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (isProView && booking.statusEnum == BookingStatus.PENDING) {
                    PrimaryButton("Confirmar", onConfirm, modifier = Modifier.weight(1f))
                    SecondaryButton("Recusar", onRefuse, modifier = Modifier.weight(1f))
                } else if (isProView && booking.statusEnum == BookingStatus.CONFIRMED) {
                    PrimaryButton("Concluir", onComplete, modifier = Modifier.weight(1f))
                    SecondaryButton("Cancelar", onCancel, modifier = Modifier.weight(1f))
                } else if (!isProView && (booking.statusEnum == BookingStatus.PENDING || booking.statusEnum == BookingStatus.CONFIRMED)) {
                    SecondaryButton("Cancelar marcação", onCancel, modifier = Modifier.fillMaxWidth())
                } else if (!isProView && booking.statusEnum == BookingStatus.COMPLETED && !booking.reviewed) {
                    PrimaryButton("Avaliar serviço", onReview, containerColor = MaterialTheme.colorScheme.secondary, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
