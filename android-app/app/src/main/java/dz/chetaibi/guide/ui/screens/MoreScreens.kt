package dz.chetaibi.guide.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dz.chetaibi.guide.data.local.EmergencyContactEntity
import dz.chetaibi.guide.data.local.PlaceEntity
import dz.chetaibi.guide.data.repository.SyncResult
import dz.chetaibi.guide.ui.components.PlaceCard
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.DangerRed
import dz.chetaibi.guide.ui.theme.EdoughPine
import dz.chetaibi.guide.ui.theme.HarborTerracotta
import dz.chetaibi.guide.ui.theme.TealDeep

@Composable
fun MoreHubScreen(
    favoriteCount: Int,
    pendingCount: Int,
    s: AppStrings,
    onOpenFavorites: () -> Unit,
    onOpenEmergency: () -> Unit,
    onOpenReport: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(s.navMore, style = MaterialTheme.typography.headlineMedium)

        MoreRowCard(Icons.Default.Favorite, s.favoritesTitle, "$favoriteCount", HarborTerracotta, onOpenFavorites)
        MoreRowCard(Icons.Default.Emergency, s.emergencyTitle, "14 · 1055 · 17 · 16", DangerRed, onOpenEmergency)
        MoreRowCard(Icons.Default.Flag, s.reportTitle, if (pendingCount > 0) "${s.pendingQueue}: $pendingCount" else "", TealDeep, onOpenReport)
        MoreRowCard(Icons.Default.Settings, s.settingsTitle, s.languageLabel, EdoughPine, onOpenSettings)
    }
}

@Composable
private fun MoreRowCard(icon: ImageVector, title: String, subtitle: String, tint: Color, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun FavoritesScreen(
    places: List<PlaceEntity>,
    favoriteIds: List<String>,
    serverApiBase: String,
    s: AppStrings,
    onBack: () -> Unit,
    onOpenPlace: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    val favPlaces = places.filter { favoriteIds.contains(it.id) }
    Column(modifier = Modifier.fillMaxSize()) {
        SubHeader(s.favoritesTitle, onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (favPlaces.isEmpty()) {
                item {
                    Text(s.favoritesEmpty, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(favPlaces, key = { it.id }) { p ->
                    PlaceCard(
                        place = p,
                        isFavorite = true,
                        serverApiBase = serverApiBase,
                        s = s,
                        onClick = { onOpenPlace(p.id) },
                        onToggleFavorite = { onToggleFavorite(p.id) },
                    )
                }
            }
        }
    }
}

@Composable
fun EmergencyScreen(
    contacts: List<EmergencyContactEntity>,
    s: AppStrings,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize()) {
        SubHeader(s.emergencyTitle, onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(contacts, key = { it.id }) { c ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(if (s.isArabic) c.labelAr else c.labelFr, fontWeight = FontWeight.Bold)
                            Text(if (s.isArabic) c.descriptionAr else c.descriptionFr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${c.number}"))) },
                            colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Default.Phone, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(c.number, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = TealDeep)
                            Spacer(Modifier.width(8.dp))
                            Text(s.safetyGuideTitle, style = MaterialTheme.typography.titleMedium)
                        }
                        Text(s.safetyGuideBody, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.DirectionsBus, contentDescription = null, tint = HarborTerracotta)
                            Spacer(Modifier.width(8.dp))
                            Text(s.transportNoteTitle, style = MaterialTheme.typography.titleMedium)
                        }
                        Text(s.transportNoteBody, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun ReportScreen(
    s: AppStrings,
    onBack: () -> Unit,
    onSubmitReport: (type: String, title: String, details: String, contact: String, onDone: (Boolean) -> Unit) -> Unit,
) {
    var reportType by remember { mutableStateOf("suggestion") }
    var title by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        SubHeader(s.reportTitle, onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(s.reportSubtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (message != null) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(message!!, modifier = Modifier.padding(12.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("suggestion", "correction", "issue", "safety").forEach { kind ->
                    FilterChip(
                        selected = reportType == kind,
                        onClick = { reportType = kind },
                        label = { Text(kind) },
                    )
                }
            }
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(s.reportFieldTitle) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text(s.reportFieldDetails) }, modifier = Modifier.fillMaxWidth(), minLines = 4)
            OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text(s.reportFieldContact) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(
                enabled = title.trim().length >= 3 && details.trim().length >= 6,
                onClick = {
                    onSubmitReport(reportType, title, details, contact) { live ->
                        message = if (live) s.sentModeration else s.queuedOffline
                        title = ""
                        details = ""
                        contact = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(s.send)
            }
        }
    }
}

@Composable
fun SettingsScreen(
    language: String,
    darkMode: Boolean,
    serverUrl: String,
    lastSyncVersion: Int,
    pendingCount: Int,
    isSyncing: Boolean,
    syncStatus: SyncResult?,
    s: AppStrings,
    onBack: () -> Unit,
    onLanguageChange: (String) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onSaveServerUrl: (String) -> Unit,
    onSyncNow: () -> Unit,
) {
    var urlDraft by remember(serverUrl) { mutableStateOf(serverUrl) }
    Column(modifier = Modifier.fillMaxSize()) {
        SubHeader(s.settingsTitle, onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.languageLabel, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(selected = language == "ar", onClick = { onLanguageChange("ar") }, label = { Text("العربية (RTL)") })
                        FilterChip(selected = language == "fr", onClick = { onLanguageChange("fr") }, label = { Text("Français (LTR)") })
                    }
                }
            }

            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(s.darkModeLabel, style = MaterialTheme.typography.titleMedium)
                    Switch(checked = darkMode, onCheckedChange = onDarkModeChange)
                }
            }

            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${s.syncNow} (v$lastSyncVersion · ${s.pendingQueue}: $pendingCount)", style = MaterialTheme.typography.titleMedium)
                    if (syncStatus != null) {
                        val txt = when (syncStatus) {
                            is SyncResult.Success -> "${s.syncOk} (v${syncStatus.latestVersion})"
                            is SyncResult.OfflineError -> s.syncOffline
                        }
                        Text(txt, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = onSyncNow, enabled = !isSyncing, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Sync, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSyncing) s.syncing else s.syncNow)
                    }
                    Spacer(Modifier.height(4.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = urlDraft,
                            onValueChange = { urlDraft = it },
                            label = { Text(s.serverUrlLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    OutlinedButton(onClick = { onSaveServerUrl(urlDraft) }) {
                        Text(s.saveServerUrl)
                    }
                }
            }

            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(s.privacyTitle, style = MaterialTheme.typography.titleMedium)
                    Text(s.privacyBody, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun SubHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
        }
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}
