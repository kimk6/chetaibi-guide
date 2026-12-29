package dz.chetaibi.guide.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Sailing
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import dz.chetaibi.guide.ui.components.detectBeachType
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.delay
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

private fun formatPlaceCount(count: Int, isArabic: Boolean): String {
    if (!isArabic) return if (count == 1) "1 lieu" else "$count lieux"
    return when {
        count == 0 -> "لا توجد معالم"
        count == 1 -> "معلم واحد"
        count == 2 -> "معلمان"
        count in 3..10 -> "$count معالم"
        else -> "$count معلماً"
    }
}

private fun formatFacilityCount(count: Int, isArabic: Boolean): String {
    if (!isArabic) return if (count == 1) "1 service" else "$count services"
    return when {
        count == 0 -> "لا توجد مرافق"
        count == 1 -> "مرفق واحد"
        count == 2 -> "مرفقان"
        count in 3..10 -> "$count مرافق"
        else -> "$count مرفقاً"
    }
}

/**
 * Completely redesigned Explore & Directory ("اكتشف" + "دليل شطايبي").
 * Streamlined compact header leaves ~60% more room for real cards, borderless soft filter pills,
 * dropdown sort menu, proper Arabic pluralization, quick emergency strip & slim contact cards!
 */
@Composable
fun ExploreScreen(
    categories: List<CategoryEntity>,
    places: List<PlaceEntity>,
    directoryItems: List<DirectoryItemEntity>,
    favoriteIds: List<String>,
    initialCategoryId: String?,
    initialTab: Int = 0,
    tabRequestKey: Int = 0,
    searchFocusTrigger: Int = 0,
    serverApiBase: String,
    s: AppStrings,
    onOpenPlace: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenMap: () -> Unit = {},
) {
    val palette = LocalChetaibiPalette.current
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var activeTab by remember(tabRequestKey, initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) } // 0 Places & Landmarks, 1 Directory
    var query by remember { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(searchFocusTrigger) {
        if (searchFocusTrigger > 0) {
            delay(140)
            runCatching { searchFocusRequester.requestFocus() }
        }
    }
    var selectedCatId by remember(initialCategoryId) { mutableStateOf(initialCategoryId ?: "all") }
    var sortMode by remember { mutableIntStateOf(0) } // 0 featured, 1 nearest, 2 top rated
    var sortMenuOpen by remember { mutableStateOf(false) }
    var selectedDirCat by remember { mutableStateOf("all") }
    var selectedBeachType by rememberSaveable { mutableStateOf("all") }
    LaunchedEffect(selectedCatId) {
        selectedBeachType = "all"
    }

    val filteredPlaces = remember(places, query, selectedCatId, selectedBeachType, sortMode) {
        val q = query.trim().lowercase()
        val list = places.filter { p ->
            val matchCat = selectedCatId == "all" || p.categoryId == selectedCatId
            val matchBeachType = selectedCatId != "cat-beaches" || selectedBeachType == "all" || detectBeachType(p) == selectedBeachType
            val matchQuery = q.isEmpty() ||
                p.nameAr.lowercase().contains(q) ||
                p.nameFr.lowercase().contains(q) ||
                p.summaryAr.lowercase().contains(q) ||
                p.summaryFr.lowercase().contains(q)
            matchCat && matchQuery && matchBeachType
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

    val sortLabels = if (s.isArabic) listOf("المميزة", "الأقرب", "الأعلى تقييماً") else listOf("Sélection", "Proches", "Mieux notés")
    val placesListState = rememberLazyListState()
    val directoryListState = rememberLazyListState()
    val headerCollapsed by remember(activeTab) {
        derivedStateOf {
            val st = if (activeTab == 0) placesListState else directoryListState
            st.firstVisibleItemIndex > 0 || st.firstVisibleItemScrollOffset > 70
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        // Ultra-clean compact header (frees maximum screen height for cards!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedVisibility(
                visible = !headerCollapsed,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Row 1: Title + Count + Segmented Pill Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (activeTab == 0) s.navExplore else if (s.isArabic) "دليل شطايبي" else "Annuaire",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                    )
                    Text(
                        text = if (activeTab == 0) {
                            formatPlaceCount(filteredPlaces.size, s.isArabic)
                        } else {
                            formatFacilityCount(filteredDirectory.size, s.isArabic)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Compact inline 2-tab pill switcher
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val tabTitles = if (s.isArabic) listOf("الأماكن", "الدليل") else listOf("Lieux", "Annuaire")
                        tabTitles.forEachIndexed { idx, label ->
                            val active = activeTab == idx
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(34.dp)
                                    .springClickable(scaleDown = 0.94f, pressAlpha = 0.9f) { activeTab = idx }
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) palette.primary else Color.Transparent)
                                    .padding(horizontal = 16.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            // Row 2: Compact Search Bar + Sort Dropdown Button (Places tab)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFEEF4F7),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFDCE7EE)),
                    modifier = Modifier.weight(1f).height(46.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = palette.primary, modifier = Modifier.size(20.dp))
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(palette.primary),
                            modifier = Modifier.weight(1f).focusRequester(searchFocusRequester),
                            decorationBox = { inner ->
                                if (query.isEmpty()) {
                                    Text(
                                        text = if (activeTab == 0) s.searchHint
                                        else if (s.isArabic) "ابحث عن مرفق أو رقم..."
                                        else "Service, numéro...",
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
                                modifier = Modifier.size(18.dp).clickable { query = "" },
                            )
                        }
                    }
                }

                if (activeTab == 0) {
                    Box {
                        Surface(
                            color = if (sortMode > 0) palette.primary.copy(alpha = 0.14f)
                            else if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFEEF4F7),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (sortMode > 0) palette.primary.copy(alpha = 0.45f)
                                else if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFDCE7EE),
                            ),
                            modifier = Modifier
                                .size(46.dp)
                                .clickable { sortMenuOpen = true },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.SwapVert,
                                    contentDescription = if (s.isArabic) "ترتيب" else "Trier",
                                    tint = if (sortMode > 0) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                            sortLabels.forEachIndexed { idx, lbl ->
                                DropdownMenuItem(
                                    text = { Text(lbl, fontWeight = if (sortMode == idx) FontWeight.Bold else FontWeight.Normal) },
                                    trailingIcon = if (sortMode == idx) {
                                        { Icon(Icons.Default.Check, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp)) }
                                    } else null,
                                    onClick = {
                                        sortMode = idx
                                        sortMenuOpen = false
                                    },
                                )
                            }
                        }
                    }
                    Surface(
                        color = palette.primary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .size(46.dp)
                            .springClickable(scaleDown = 0.92f, onClick = onOpenMap),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Map,
                                contentDescription = if (s.isArabic) "الخريطة" else "Carte",
                                tint = palette.primary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }
            }

                }
            }

            // Row 3: Sleek Borderless Tonal Category Pills (replaces harsh outlined FilterChips!)
            if (activeTab == 0) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        SoftPillChip(
                            label = s.allCategories,
                            active = selectedCatId == "all",
                            accent = palette.primary,
                            onClick = { selectedCatId = "all" },
                        )
                    }
                    items(categories, key = { it.id }) { cat ->
                        SoftPillChip(
                            label = if (s.isArabic) cat.nameAr else cat.nameFr,
                            active = selectedCatId == cat.id,
                            accent = palette.primary,
                            onClick = { selectedCatId = cat.id },
                        )
                    }}
                if (selectedCatId == "cat-beaches") {
                    val beachOptions = if (s.isArabic) {
                        listOf(
                            "all" to "الكل",
                            "sandy" to "رملي",
                            "rocky" to "صخري",
                            "pebble" to "حصوي/مختلط",
                        )
                    } else {
                        listOf(
                            "all" to "Tous",
                            "sandy" to "Sable",
                            "rocky" to "Rocheux",
                            "pebble" to "Galets",
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(beachOptions, key = { it.first }) { (typeKey, label) ->
                            SoftPillChip(
                                label = label,
                                active = selectedBeachType == typeKey,
                                accent = palette.primary,
                                onClick = { selectedBeachType = typeKey },
                            )
                        }
                    }
                }
                // }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(DIRECTORY_CATEGORIES, key = { it.id }) { cat ->
                        SoftPillChip(
                            label = if (s.isArabic) cat.labelAr else cat.labelFr,
                            active = selectedDirCat == cat.id,
                            accent = cat.tint,
                            onClick = { selectedDirCat = cat.id },
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
        )

        // Content lists
        if (activeTab == 0) {
            LazyColumn(
                state = placesListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 116.dp),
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
                state = directoryListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 116.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Quick 1-tap emergency dial strip on unfiltered Directory view
                if (selectedDirCat == "all" && query.isBlank()) {
                    item(key = "quick_emergency_bar") {
                        Column(
                            modifier = Modifier.padding(bottom = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (s.isArabic) "أرقام الاستعجال السريعة" else "Numéros d’urgence",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val quickNums = listOf(
                                    Triple("14", if (s.isArabic) "الحماية" else "Prot. civ.", Color(0xFFDC2626)),
                                    Triple("16", if (s.isArabic) "الإسعاف" else "SAMU", Color(0xFFE11D48)),
                                    Triple("1055", if (s.isArabic) "الدرك" else "Gend.", Color(0xFF1D4ED8)),
                                    Triple("17", if (s.isArabic) "الأمن" else "Police", Color(0xFF0284C7)),
                                )
                                quickNums.forEach { (num, lbl, col) ->
                                    Surface(
                                        color = col.copy(alpha = if (isDark) 0.18f else 0.09f),
                                        border = BorderStroke(1.dp, col.copy(alpha = 0.25f)),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .springClickable(scaleDown = 0.94f) {
                                                dz.chetaibi.guide.ui.util.SafeIntents.openDialer(context, num, s.isArabic)
                                            },
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(1.dp),
                                        ) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(
                                                    text = num,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Black,
                                                    color = col,
                                                    maxLines = 1,
                                                )
                                            }
                                            Text(
                                                text = lbl,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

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
private fun SoftPillChip(
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Surface(
        color = if (active) accent else if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFEEF4F7),
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier
            .height(34.dp)
            .springClickable(scaleDown = 0.95f, onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * Slim, crisp, scannable Directory contact card (replaces bloated full-width call bars!).
 */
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
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(meta.tint.copy(alpha = 0.12f)),
            ) {
                Icon(
                    imageVector = directoryIcon(entry.category),
                    contentDescription = null,
                    tint = meta.tint,
                    modifier = Modifier.size(24.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = meta.tint.copy(alpha = 0.11f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = if (s.isArabic) meta.labelAr else meta.labelFr,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = meta.tint,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }

                if (desc.isNotBlank()) {
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (entry.addressAr.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                        Text(
                            text = entry.addressAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (entry.openingHoursAr.isNotBlank()) {
                    val isAlwaysOpen = entry.openingHoursAr.contains("24/24") || entry.openingHoursAr.contains("24h")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = if (isAlwaysOpen) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                        Text(
                            text = entry.openingHoursAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isAlwaysOpen) Color(0xFF15803D) else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isAlwaysOpen) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isAlwaysOpen) {
                            Surface(
                                color = Color(0xFF16A34A).copy(alpha = 0.12f),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = if (s.isArabic) "مفتوح الآن" else "Ouvert",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = Color(0xFF15803D),
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }

                if (hasPhone || hasCoords) {
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (hasPhone) {
                            Surface(
                                color = palette.primary.copy(alpha = 0.13f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .springClickable(scaleDown = 0.95f) {
                                        dz.chetaibi.guide.ui.util.SafeIntents.openDialer(context, entry.phone, s.isArabic)
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = if (s.isArabic) "اتصال" else "Appeler",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = entry.phone,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                        if (hasCoords) {
                            val lat = entry.latitude!!
                            val lng = entry.longitude!!
                            Surface(
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .springClickable(scaleDown = 0.95f) {
                                        dz.chetaibi.guide.ui.util.SafeIntents.openGeo(context, lat, lng, title, s.isArabic)
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(Icons.Default.Directions, contentDescription = null, tint = palette.primary, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = if (s.isArabic) "الاتجاهات" else "Itinéraire",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
