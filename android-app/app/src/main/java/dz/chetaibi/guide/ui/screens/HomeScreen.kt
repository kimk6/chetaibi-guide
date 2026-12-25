package dz.chetaibi.guide.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dz.chetaibi.guide.R
import dz.chetaibi.guide.data.local.CategoryEntity
import dz.chetaibi.guide.data.local.EventEntity
import dz.chetaibi.guide.data.local.MunicipalityProfileEntity
import dz.chetaibi.guide.data.local.PlaceEntity
import dz.chetaibi.guide.data.local.ThenAndNowEntity
import dz.chetaibi.guide.data.remote.WeatherResponseDto
import dz.chetaibi.guide.ui.components.PlaceCard
import dz.chetaibi.guide.ui.components.PlaceMediaImage
import dz.chetaibi.guide.ui.components.ThenAndNowSlider
import dz.chetaibi.guide.ui.components.categoryIcon
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.HarborTerracotta
import dz.chetaibi.guide.ui.theme.SandGold
import dz.chetaibi.guide.ui.theme.TealDeep

@Composable
fun HomeScreen(
    categories: List<CategoryEntity>,
    places: List<PlaceEntity>,
    events: List<EventEntity>,
    municipality: MunicipalityProfileEntity?,
    thenAndNow: List<ThenAndNowEntity>,
    weather: WeatherResponseDto?,
    weatherLoading: Boolean,
    favoriteIds: List<String>,
    serverApiBase: String,
    s: AppStrings,
    onSelectCategory: (String) -> Unit,
    onOpenExploreSearch: () -> Unit,
    onOpenPlace: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenMap: () -> Unit,
    onOpenEmergency: () -> Unit,
    onOpenMunicipality: (Int) -> Unit,
    onOpenRoutes: () -> Unit,
    onOpenWeather: () -> Unit,
) {
    val featured = places.filter { it.isFeatured }.ifEmpty { places.take(4) }
    val beaches = places.filter { it.categoryId == "cat-beaches" }
    val spotlightCompare = thenAndNow.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Flagship coastal + municipal hero banner (zero sync/version/URL badges)
        item {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(312.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.chetaibi_hero_baie),
                        contentDescription = s.appTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF062027).copy(alpha = 0.25f),
                                        Color(0xFF062027).copy(alpha = 0.12f),
                                        Color(0xFF062027).copy(alpha = 0.92f),
                                    )
                                )
                            )
                    )
                    Surface(
                        color = SandGold.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(16.dp),
                    ) {
                        Text(
                            text = if (s.isArabic) "ولاية عنابة · الجزائر" else "Annaba · Algérie",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF10252A),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 20.dp, end = 20.dp, bottom = 42.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = s.appTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = s.appSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFD9F1F4),
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenMap,
                                colors = ButtonDefaults.buttonColors(containerColor = HarborTerracotta),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                            ) {
                                Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.navMap, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = { onOpenMunicipality(0) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.22f), contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                            ) {
                                Icon(Icons.Default.AccountBalance, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.navRoutes, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = onOpenEmergency,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.16f), contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                            ) {
                                Icon(Icons.Default.Emergency, contentDescription = null, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }

                // Floating rounded search bar overlapping hero bottom
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .offset(y = (-24).dp)
                        .clickable { onOpenExploreSearch() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = TealDeep)
                        Text(
                            text = s.searchHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Live Weather & Sea Conditions flagship card (strictly Chétaïbi)
        item {
            WeatherSeaCompactCard(
                weather = weather,
                loading = weatherLoading,
                s = s,
                onClick = onOpenWeather,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        // Quick Services Grid (Weather, Municipality, Then & Now, Routes, Emergency)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickActionTile(
                    icon = Icons.Default.AccountBalance,
                    label = if (s.isArabic) "البلدية" else "APC",
                    tint = TealDeep,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenMunicipality(0) },
                )
                QuickActionTile(
                    icon = Icons.Default.Compare,
                    label = if (s.isArabic) "أمس/اليوم" else "Hier/Auj.",
                    tint = HarborTerracotta,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenMunicipality(2) },
                )
                QuickActionTile(
                    icon = Icons.Default.Route,
                    label = if (s.isArabic) "مسارات" else "Circuits",
                    tint = Color(0xFF2D6A4F),
                    modifier = Modifier.weight(1f),
                    onClick = onOpenRoutes,
                )
                QuickActionTile(
                    icon = Icons.Default.Emergency,
                    label = if (s.isArabic) "الطوارئ" else "Urgences",
                    tint = Color(0xFFB42318),
                    modifier = Modifier.weight(1f),
                    onClick = onOpenEmergency,
                )
            }
        }

        // Icon-bearing categories row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = s.categoriesTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(categories, key = { it.id }) { cat ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .width(106.dp)
                                .clickable { onSelectCategory(cat.id) },
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 13.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                ) {
                                    Icon(categoryIcon(cat.iconKey), contentDescription = null, tint = TealDeep, modifier = Modifier.size(22.dp))
                                }
                                Text(
                                    text = if (s.isArabic) cat.nameAr else cat.nameFr,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Beaches carousel
        if (beaches.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (s.isArabic) "شواطئ وخلجان شطايبي" else "Plages & Criques",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(beaches, key = { "b_${it.id}" }) { b ->
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                                modifier = Modifier
                                    .width(220.dp)
                                    .height(152.dp)
                                    .clickable { onOpenPlace(b.id) },
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    PlaceMediaImage(
                                        imageUrl = b.imageUrl,
                                        fallbackKey = b.imageKey,
                                        serverApiBase = serverApiBase,
                                        contentDescription = if (s.isArabic) b.nameAr else b.nameFr,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC062027))))
                                    )
                                    Text(
                                        text = if (s.isArabic) b.nameAr else b.nameFr,
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Spotlight "بين الأمس واليوم" interactive slider right on Home!
        if (spotlightCompare != null) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (s.isArabic) "بين الأمس واليوم" else "Hier & Aujourd’hui",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        TextButton(onClick = { onOpenMunicipality(2) }) {
                            Text(if (s.isArabic) "عرض الكل" else "Voir tout")
                        }
                    }
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThenAndNowSlider(
                                oldImageUrl = spotlightCompare.oldImageUrl,
                                newImageUrl = spotlightCompare.newImageUrl,
                                oldLabel = spotlightCompare.oldYearLabel,
                                newLabel = spotlightCompare.newYearLabel,
                                serverApiBase = serverApiBase,
                                height = 205.dp,
                            )
                            Text(
                                text = if (s.isArabic) spotlightCompare.titleAr else spotlightCompare.titleFr,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        // APC Chétaïbi Municipal Spotlight Card
        if (municipality != null) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = TealDeep),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onOpenMunicipality(0) },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        PlaceMediaImage(
                            imageUrl = municipality.heroImageUrl,
                            fallbackKey = "chetaibi_fishing_port",
                            serverApiBase = serverApiBase,
                            contentDescription = municipality.nameAr,
                            modifier = Modifier
                                .size(82.dp)
                                .clip(RoundedCornerShape(16.dp)),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (s.isArabic) municipality.nameAr else municipality.nameFr,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (s.isArabic) municipality.foundedNoteAr else municipality.foundedNoteFr,
                                style = MaterialTheme.typography.bodySmall,
                                color = SandGold,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = if (s.isArabic) "تعرّف على المصالح الإدارية ورؤساء البلدية (1962 – الآن)" else "Services municipaux & présidents d’APC (1962 – Présent)",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD9F1F4),
                                maxLines = 2,
                            )
                        }
                    }
                }
            }
        }

        if (events.isNotEmpty()) {
            item {
                val alert = events.first()
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(HarborTerracotta.copy(alpha = 0.14f)),
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = HarborTerracotta, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(if (s.isArabic) alert.titleAr else alert.titleFr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (s.isArabic) alert.bodyAr else alert.bodyFr,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = s.featuredTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        items(featured, key = { it.id }) { place ->
            PlaceCard(
                place = place,
                isFavorite = favoriteIds.contains(place.id),
                serverApiBase = serverApiBase,
                s = s,
                onClick = { onOpenPlace(place.id) },
                onToggleFavorite = { onToggleFavorite(place.id) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 2.dp,
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.12f)),
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
