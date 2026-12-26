package dz.chetaibi.guide.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import dz.chetaibi.guide.data.local.HistoryEntryEntity
import dz.chetaibi.guide.data.local.ItineraryEntity
import dz.chetaibi.guide.data.local.PlaceEntity
import dz.chetaibi.guide.ui.components.PlaceMediaImage
import dz.chetaibi.guide.ui.components.StatusPill
import dz.chetaibi.guide.ui.components.springClickable
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.LocalChetaibiPalette
import dz.chetaibi.guide.ui.util.ChetaibiSeason

private data class LocalStop(
    @SerializedName(value = "place_id", alternate = ["placeId"]) val placeId: String = "",
    @SerializedName(value = "stop_order", alternate = ["stopOrder", "order"]) val order: Int = 1,
    @SerializedName(value = "note_ar", alternate = ["noteAr"]) val noteAr: String = "",
    @SerializedName(value = "note_fr", alternate = ["noteFr"]) val noteFr: String = "",
)

@Composable
fun RoutesAndHistoryScreen(
    itineraries: List<ItineraryEntity>,
    historyEntries: List<HistoryEntryEntity>,
    places: List<PlaceEntity>,
    serverApiBase: String,
    s: AppStrings,
    onOpenPlace: (String) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val palette = LocalChetaibiPalette.current
    var mode by remember { mutableIntStateOf(0) } // 0 itineraries, 1 history
    val gson = remember { Gson() }
    val stopListType = remember { object : TypeToken<List<LocalStop>>() {}.type }

    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
                Text(s.itinerariesTab, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text(s.itinerariesTab) })
                FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text(s.historyTab) })
            }
        }

        if (mode == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(itineraries, key = { it.id }) { itn ->
                    val stops: List<LocalStop> = remember(itn.stopsJson) {
                        try {
                            gson.fromJson(itn.stopsJson, stopListType) ?: emptyList()
                        } catch (_: Exception) {
                            emptyList()
                        }
                    }
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            PlaceMediaImage(
                                imageUrl = itn.imageUrl,
                                fallbackKey = itn.imageKey,
                                serverApiBase = serverApiBase,
                                contentDescription = if (s.isArabic) itn.titleAr else itn.titleFr,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(158.dp),
                            )
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    if (s.isArabic) itn.titleAr else itn.titleFr,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    if (s.isArabic) itn.summaryAr else itn.summaryFr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusPill("${itn.distanceKm} ${s.kmUnit}", palette.primary.copy(alpha = 0.14f), MaterialTheme.colorScheme.primary)
                                    StatusPill("${itn.durationMinutes} ${s.minUnit}", palette.emerald.copy(alpha = 0.14f), palette.emerald)
                                    StatusPill("${stops.size} ${s.stopsLabel}", palette.accent.copy(alpha = 0.14f), palette.accent)
                                }
                                stops.sortedBy { it.order }.forEach { st ->
                                    val p = places.find { it.id == st.placeId }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .springClickable(enabled = p != null, scaleDown = 0.975f, pressAlpha = 0.92f) { p?.let { onOpenPlace(it.id) } },
                                    ) {
                                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.primary),
                                            ) {
                                                Text("${st.order}", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = p?.let { if (s.isArabic) it.nameAr else it.nameFr } ?: st.placeId,
                                                    fontWeight = FontWeight.SemiBold,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                )
                                                val note = if (s.isArabic) st.noteAr else st.noteFr
                                                if (note.isNotBlank()) {
                                                    Text(note, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(historyEntries, key = { it.id }) { h ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(ChetaibiSeason.formatPeriodRange(h.yearRange, s.isArabic), palette.accent.copy(alpha = 0.14f), palette.accent)
                                Text(if (s.isArabic) h.eraLabelAr else h.eraLabelFr, style = MaterialTheme.typography.labelMedium, color = palette.primary)
                            }
                            Text(if (s.isArabic) h.titleAr else h.titleFr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(if (s.isArabic) h.bodyAr else h.bodyFr, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
