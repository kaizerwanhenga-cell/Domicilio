package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun ExploreScreen(
    prosState: UiState<List<ProfessionalProfile>>,
    services: List<BeautyService>,
    myBlocked: Set<String>,
    onOpenProfile: (ProfessionalProfile) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<BeautyCategory?>(null) }
    var selectedProvince by remember { mutableStateOf<String?>(null) }
    var sortMode by remember { mutableStateOf("rating") } // rating, recent, price

    val allPros = (prosState as? UiState.Success)?.data.orEmpty()
    val allServices = services

    val minPriceByPro = remember(allServices) {
        allServices.groupBy { it.ownerId }
            .mapValues { (_, list) -> list.minOfOrNull { it.priceKz } ?: Long.MAX_VALUE }
    }

    val filtered = remember(allPros, allServices, query, selectedCategory, selectedProvince, sortMode, myBlocked) {
        val q = query.trim().lowercase()
        allPros
            .filter { it.ownerId !in myBlocked }
            .filter { selectedCategory == null || it.categories.any { c -> BeautyCategory.fromKey(c) == selectedCategory } }
            .filter { selectedProvince == null || it.province.equals(selectedProvince, ignoreCase = true) }
            .filter { pro ->
                if (q.isEmpty()) true
                else {
                    pro.businessName.lowercase().contains(q) ||
                        pro.fullName.lowercase().contains(q) ||
                        pro.province.lowercase().contains(q) ||
                        pro.municipality.lowercase().contains(q) ||
                        pro.neighborhood.lowercase().contains(q) ||
                        pro.categories.any { BeautyCategory.fromKey(it).label.lowercase().contains(q) } ||
                        allServices.any { it.ownerId == pro.ownerId && it.name.lowercase().contains(q) }
                }
            }
            .let { list ->
                when (sortMode) {
                    "price" -> list.sortedBy { minPriceByPro[it.ownerId] ?: Long.MAX_VALUE }
                    "recent" -> list.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    else -> list.sortedWith(compareByDescending<ProfessionalProfile> { it.featuredActive }.thenByDescending { it.ratingAvg })
                }
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        CompactTopBar(title = "Explorar")

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                TgTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = "Pesquisar profissional, serviço ou bairro",
                    leadingIcon = Icons.Outlined.Search,
                    testTag = "explore_search_input"
                )
            }

            CategoryFilterChips(
                selected = selectedCategory,
                onSelect = { selectedCategory = it }
            )

            // Sort + Province chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    TgFilterChip("Melhor avaliação", sortMode == "rating") { sortMode = "rating" }
                }
                item {
                    TgFilterChip("Mais recentes", sortMode == "recent") { sortMode = "recent" }
                }
                item {
                    TgFilterChip("Menor preço", sortMode == "price") { sortMode = "price" }
                }
                items(listOf("Luanda", "Benguela", "Huíla", "Huambo")) { prov ->
                    TgFilterChip(prov, selectedProvince == prov) {
                        selectedProvince = if (selectedProvince == prov) null else prov
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        when (prosState) {
            is UiState.Loading -> LoadingView()
            is UiState.Error -> ErrorStateView(prosState.message)
            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.SearchOff,
                        title = "Não encontrámos resultados",
                        subtitle = "Tenta alterar os filtros de categoria, província ou pesquisa.",
                        actionText = "Limpar filtros",
                        onAction = {
                            query = ""
                            selectedCategory = null
                            selectedProvince = null
                        }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { pro ->
                            val minPrice = minPriceByPro[pro.ownerId]?.takeIf { it < Long.MAX_VALUE }
                            ExploreProCard(
                                pro = pro,
                                minPriceKz = minPrice,
                                onClick = { onOpenProfile(pro) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreProCard(
    pro: ProfessionalProfile,
    minPriceKz: Long?,
    onClick: () -> Unit
) {
    val feedback = LocalAppFeedback.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                feedback.tap()
                onClick()
            }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProfileAvatar(photoUrl = pro.photoUrl, name = pro.businessName, size = 60.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = pro.businessName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (pro.premiumActive) StatusPill("Premium", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary)
                }
                Text(
                    text = pro.categories.joinToString(" • ") { BeautyCategory.fromKey(it).label },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RatingDisplay(rating = pro.ratingAvg, count = pro.ratingCount)
                    Text(
                        text = pro.municipality.ifBlank { pro.province },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                if (minPriceKz != null) {
                    Text(
                        text = "Desde ${KzFormatter.format(minPriceKz)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = "Ver perfil", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
