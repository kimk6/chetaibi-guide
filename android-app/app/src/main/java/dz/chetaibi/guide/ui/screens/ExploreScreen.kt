package dz.chetaibi.guide.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dz.chetaibi.guide.data.local.CategoryEntity
import dz.chetaibi.guide.data.local.PlaceEntity
import dz.chetaibi.guide.ui.components.PlaceCard
import dz.chetaibi.guide.ui.i18n.AppStrings

@Composable
fun ExploreScreen(
    categories: List<CategoryEntity>,
    places: List<PlaceEntity>,
    favoriteIds: List<String>,
    initialCategoryId: String?,
    serverApiBase: String,
    s: AppStrings,
    onOpenPlace: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selectedCatId by remember(initialCategoryId) { mutableStateOf(initialCategoryId ?: "all") }

    val filtered = remember(places, query, selectedCatId) {
        val q = query.trim().lowercase()
        places.filter { p ->
            val matchCat = selectedCatId == "all" || p.categoryId == selectedCatId
            val matchQuery = q.isEmpty() ||
                p.nameAr.lowercase().contains(q) ||
                p.nameFr.lowercase().contains(q) ||
                p.summaryAr.lowercase().contains(q) ||
                p.summaryFr.lowercase().contains(q)
            matchCat && matchQuery
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(s.navExplore, style = MaterialTheme.typography.headlineMedium)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(s.searchHint) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCatId == "all",
                        onClick = { selectedCatId = "all" },
                        label = { Text(s.allCategories) },
                    )
                }
                items(categories, key = { it.id }) { cat ->
                    FilterChip(
                        selected = selectedCatId == cat.id,
                        onClick = { selectedCatId = cat.id },
                        label = { Text(if (s.isArabic) cat.nameAr else cat.nameFr) },
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (filtered.isEmpty()) {
                item {
                    Text(
                        text = s.noResults,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 32.dp),
                    )
                }
            } else {
                items(filtered, key = { it.id }) { place ->
                    PlaceCard(
                        place = place,
                        isFavorite = favoriteIds.contains(place.id),
                        serverApiBase = serverApiBase,
                        s = s,
                        onClick = { onOpenPlace(place.id) },
                        onToggleFavorite = { onToggleFavorite(place.id) },
                    )
                }
            }
        }
    }
}
