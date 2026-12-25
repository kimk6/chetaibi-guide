package dz.chetaibi.guide.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Sailing
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dz.chetaibi.guide.data.local.CategoryEntity
import dz.chetaibi.guide.data.local.DirectoryItemEntity
import dz.chetaibi.guide.data.local.PlaceEntity
import dz.chetaibi.guide.data.repository.GeoUtils
import dz.chetaibi.guide.ui.components.DIRECTORY_CATEGORIES
import dz.chetaibi.guide.ui.components.PlaceCard
import dz.chetaibi.guide.ui.components.directoryCategoryMeta
import dz.chetaibi.guide.ui.components.springClickable
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.LocalChetaibiPalette

private fun directoryIcon(cat: String): ImageVector = when (cat) {
    "admin" -> Icons.Default.AccountBalance
    "health" -> Icons.Default.LocalHospital
    "transport" -> Icons.Default.DirectionsBus
    "tourism" -> Icons.Default.Sailing
    "education" -> Icons.Default.School
    "religion" -> Icons.Default.Mosque
    "commerce" -> Icons.Default.Storefront
    else -> Icons.Default.Place
}

@Composable
fun ExploreScreen(
    categories: List<CategoryEntity>,
    places: List<PlaceEntity>,
    directoryItems: List<DirectoryItemEntity>,
    favoriteIds: List<String>,
    initialCategoryId: String?,
    serverApiBase: String,
    s: AppStrings,
    onOpenPlace: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    val palette = LocalChetaibiPalette.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 Places & Landmarks, 1 Directory (دليل شطايبي)
    var query by remember { mutableStateOf("") }
    var selectedCatId by remember(initialCategoryId) { mutableStateOf(initialCategoryId ?: "all") }
    var sortMode by remember { mutableIntStateOf(0) } // 0 default, 1 nearest, 2 top rated
    var selectedDirCat by remember { mutableStateOf("all") }

    val filteredPlaces = remember(places, query, selectedCatId, sortMode) {
        val q = query.trim().lowercase()
        val list = places.filter { p ->
            val matchCat = selectedCatId == "all" || p.categoryId == selectedCatId
            val matchQuery = q.isEmpty() ||
                p.nameAr.lowercase().contains(q) ||
                p.nameFr.lowercase().contains(q) ||
                p.summaryAr.lowercase().contains(q) ||
                p.summaryFr.lowercase().contains(q)
            matchCat && matchQuery
        }
        when (sortMode) {
            1 -> list.sortedBy {
                if (it.latitude != null && it.longitude != null)
                    GeoUtils.haversineKm(GeoUtils.CHETAIBI_CENTER_LAT, GeoUtils.CHETAIBI_CENTER_LNG, it.latitude, it.longitude)
                else 999.0
            }
            2 -> list.sortedByDescending { it.avgRating }
            else -> list
        }
    }

    val filteredDirectory = remember(directoryItems, query, selectedDirCat) {
        val q = query.trim().lowercase()
        directoryItems.filter { item ->
            val matchCat = selectedDirCat == "all" || item.category == selectedDirCat
            val matchQuery = q.isEmpty() ||
                item.nameAr.lowercase().contains(q) ||
                item.nameFr.lowercase().contains(q) ||
                item.descriptionAr.lowercase().contains(q) ||
                item.descriptionFr.lowercase().contains(q) ||
                item.addressAr.lowercase().contains(q) ||
                item.phone.lowercase().contains(q)
            matchCat && matchQuery
        }
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (activeTab == 0) s.navExplore else if (s.isArabic) "دليل شطايبي" else "Annuaire",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    text = if (activeTab == 0) {
                        if (s.isArabic) "${filteredPlaces.size} معلم" else "${filteredPlaces.size} lieux"
                    } else {
                        if (s.isArabic) "${filteredDirectory.size} مرفق" else "${filteredDirectory.size} services"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Sleek 2-tab pill switcher: الأماكن والمعالم | دليل شطايبي
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val tabTitles = if (s.isArabic) {
                        listOf("الأماكن والمعالم", "دليل شطايبي")
                    } else {
                        listOf("Lieux & Plages", "Annuaire")
                    }
                    tabTitles.forEachIndexed { idx, label ->
                        val active = activeTab == idx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) palette.primary else Color.Transparent)
                                .springClickable(scaleDown = 0.96f) { activeTab = idx },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            // Unified soft floating search pill matching HomeScreen
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = palette.primary)
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(palette.primary),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (query.isEmpty()) {
                                Text(
                                    text = if (activeTab == 0) s.searchHint
                                    else if (s.isArabic) "ابحث عن مرفق، مؤسسة أو رقم..."
                                    else "Service, institution, numéro...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            inner()
                        },
                    )
                    if (query.isNotEmpty()) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable { query = "" },
                        )
                    }
                }
            }

            if (activeTab == 0) {
                // Places categories row
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = selectedCatId == "all",
                            onClick = { selectedCatId = "all" },
                            label = { Text(s.allCategories, maxLines = 1, softWrap = false) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.primary.copy(alpha = 0.16f),
                                selectedLabelColor = palette.primaryDark,
                            ),
                        )
                    }
                    items(categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCatId == cat.id,
                            onClick = { selectedCatId = cat.id },
                            label = { Text(if (s.isArabic) cat.nameAr else cat.nameFr, maxLines = 1, softWrap = false) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.primary.copy(alpha = 0.16f),
                                selectedLabelColor = palette.primaryDark,
                            ),
                        )
                    }
                }

                // Quick smart sort bar
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val sorts = if (s.isArabic) listOf("المميزة", "الأقرب", "الأعلى تقييماً") else listOf("Sélection", "Proches", "Mieux notés")
                    sorts.forEachIndexed { idx, lbl ->
                        val active = sortMode == idx
                        Surface(
                            color = if (active) palette.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable { sortMode = idx },
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            } else {
                // Directory categories row
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(DIRECTORY_CATEGORIES, key = { it.id }) { cat ->
                        val selected = selectedDirCat == cat.id
                        FilterChip(
                            selected = selected,
                            onClick = { selectedDirCat = cat.id },
                            label = {
                                Text(
                                    text = if (s.isArabic) cat.labelAr else cat.labelFr,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cat.tint.copy(alpha = 0.15f),
                                selectedLabelColor = cat.tint,
                            ),
                        )
                    }
                }
            }
        }

        if (activeTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (filteredPlaces.isEmpty()) {
                    item {
                        Text(
                            text = s.noResults,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 32.dp),
                        )
                    }
                } else {
                    items(filteredPlaces, key = { it.id }) { place ->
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
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (filteredDirectory.isEmpty()) {
                    item {
                        Text(
                            text = if (s.isArabic) "لا توجد مرافق مطابقة للبحث حالياً." else "Aucun service trouvé.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 32.dp),
                        )
                    }
                } else {
                    items(filteredDirectory, key = { it.id }) { entry ->
                        DirectoryItemCard(entry = entry, s = s)
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectoryItemCard(entry: DirectoryItemEntity, s: AppStrings) {
    val context = LocalContext.current
    val palette = LocalChetaibiPalette.current
    val meta = directoryCategoryMeta(entry.category)
    val title = if (s.isArabic) entry.nameAr else entry.nameFr.ifBlank { entry.nameAr }
    val desc = if (s.isArabic) entry.descriptionAr else entry.descriptionFr.ifBlank { entry.descriptionAr }
    val hasPhone = entry.phone.isNotBlank()
    val hasCoords = entry.latitude != null && entry.longitude != null

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(meta.tint.copy(alpha = 0.13f)),
                ) {
                    Icon(
                        imageVector = directoryIcon(entry.category),
                        contentDescription = null,
                        tint = meta.tint,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = meta.tint.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = if (s.isArabic) meta.labelAr else meta.labelFr,
                                style = MaterialTheme.typography.labelSmall,
                                color = meta.tint,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        if (hasPhone) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = entry.phone,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.primary,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (desc.isNotBlank()) {
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (entry.addressAr.isNotBlank() || entry.openingHoursAr.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (entry.addressAr.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = entry.addressAr,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (entry.openingHoursAr.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Default.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = entry.openingHoursAr,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (hasPhone || hasCoords) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (hasPhone) {
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${entry.phone.trim()}"))
                                runCatching { context.startActivity(intent) }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(17.dp))
                            Text(
                                text = if (s.isArabic) "اتصال" else "Appeler",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                    if (hasCoords) {
                        val lat = entry.latitude!!
                        val lng = entry.longitude!!
                        OutlinedButton(
                            onClick = {
                                val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(title)})")
                                val intent = Intent(Intent.ACTION_VIEW, uri)
                                runCatching { context.startActivity(intent) }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                        ) {
                            Icon(Icons.Default.Directions, contentDescription = null, tint = palette.primary, modifier = Modifier.size(17.dp))
                            Text(
                                text = if (s.isArabic) "الاتجاهات" else "Itinéraire",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.primary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
