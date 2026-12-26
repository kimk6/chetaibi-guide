package dz.chetaibi.guide.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dz.chetaibi.guide.data.local.EmergencyContactEntity
import dz.chetaibi.guide.data.local.PlaceEntity
import dz.chetaibi.guide.ui.components.PlaceCard
import dz.chetaibi.guide.ui.components.springClickable
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.ChetaibiPresets
import dz.chetaibi.guide.ui.theme.DangerRed
import dz.chetaibi.guide.ui.theme.EdoughPine
import dz.chetaibi.guide.ui.theme.HarborTerracotta
import dz.chetaibi.guide.ui.theme.LocalChetaibiPalette
import dz.chetaibi.guide.ui.theme.TealDeep
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MoreHubScreen(
    favoriteCount: Int,
    s: AppStrings,
    onOpenFavorites: () -> Unit,
    onOpenRoutes: () -> Unit,
    onOpenEmergency: () -> Unit,
    onOpenReport: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = LocalChetaibiPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(s.navMore, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            Text(
                if (s.isArabic) "خدمات الزائر، الطوارئ، الألوان والتفضيلات" else "Services pratiques, urgences, thèmes et préférences",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(2.dp))

        MoreRowCard(
            Icons.Default.Favorite,
            s.favoritesTitle,
            if (favoriteCount > 0) (if (s.isArabic) "$favoriteCount وجهات محفوظة" else "$favoriteCount lieux enregistrés") else (if (s.isArabic) "احفظ شواطئك ومعالمك المفضلة" else "Enregistrez vos coups de cœur"),
            palette.accent,
            onOpenFavorites,
        )
        MoreRowCard(
            Icons.Default.DirectionsBus,
            s.itinerariesTab,
            if (s.isArabic) "جولات جاهزة لاستكشاف شطايبي" else "Parcours prêts pour explorer Chétaïbi",
            palette.primary,
            onOpenRoutes,
        )
        MoreRowCard(
            Icons.Default.PhoneInTalk,
            s.emergencyTitle,
            "14 · 1055 · 17 · 16",
            DangerRed,
            onOpenEmergency,
        )
        MoreRowCard(
            Icons.Default.Flag,
            s.reportTitle,
            if (s.isArabic) "أرسل اقتراحاً أو ملاحظة" else "Envoyer une suggestion ou un signalement",
            palette.primaryDark,
            onOpenReport,
        )
        MoreRowCard(
            Icons.Default.Palette,
            s.settingsTitle,
            if (s.isArabic) "ألوان التطبيق، الوضع الليلي واللغة" else "Thèmes, mode sombre et langue",
            palette.emerald,
            onOpenSettings,
        )
    }
}

@Composable
private fun MoreRowCard(icon: ImageVector, title: String, subtitle: String, tint: Color, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth().springClickable(scaleDown = 0.975f, pressAlpha = 0.94f, onClick = onClick),
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.12f)),
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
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
                            onClick = { dz.chetaibi.guide.ui.util.SafeIntents.openDialer(context, c.number, s.isArabic) },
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
    var sending by remember { mutableStateOf(false) }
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 2.dp),
            ) {
                val reportOptions = if (s.isArabic) {
                    listOf(
                        "suggestion" to "اقتراح",
                        "correction" to "تصحيح",
                        "issue" to "مشكلة",
                        "safety" to "سلامة",
                    )
                } else {
                    listOf(
                        "suggestion" to "Suggestion",
                        "correction" to "Correction",
                        "issue" to "Problème",
                        "safety" to "Sécurité",
                    )
                }
                reportOptions.forEach { (kind, label) ->
                    FilterChip(
                        selected = reportType == kind,
                        onClick = { reportType = kind },
                        label = { Text(label) },
                    )
                }
            }
            OutlinedTextField(value = title, onValueChange = { title = it.take(140) }, label = { Text(s.reportFieldTitle) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = details, onValueChange = { details = it.take(2000) }, label = { Text(s.reportFieldDetails) }, modifier = Modifier.fillMaxWidth(), minLines = 4)
            OutlinedTextField(value = contact, onValueChange = { contact = it.take(120) }, label = { Text(s.reportFieldContact) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(
                enabled = !sending && title.trim().length >= 3 && details.trim().length >= 6,
                onClick = {
                    if (sending) return@Button
                    sending = true
                    onSubmitReport(reportType, title, details, contact) { live ->
                        sending = false
                        message = if (live) s.sentModeration else s.queuedOffline
                        title = ""
                        details = ""
                        contact = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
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
    colorTheme: String,
    s: AppStrings,
    onBack: () -> Unit,
    onLanguageChange: (String) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onColorThemeChange: (String) -> Unit,
    onPreviewOnboarding: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activePalette = LocalChetaibiPalette.current
    var cacheNotice by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        SubHeader(s.settingsTitle, onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Vibrant Color Theme Picker (3 Modern Pop Palettes)
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(activePalette.primary.copy(alpha = 0.14f)),
                        ) {
                            Icon(Icons.Default.Palette, contentDescription = null, tint = activePalette.primary, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (s.isArabic) "ألوان التطبيق والمظهر" else "Thème & palette de couleurs",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = if (s.isArabic) "اختر الهوية اللونية المناسبة لك" else "Choisissez votre ambiance côtière",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ChetaibiPresets.forEach { preset ->
                            val selected = colorTheme == preset.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .springClickable(scaleDown = 0.97f, pressAlpha = 0.94f) { onColorThemeChange(preset.id) }
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (selected) preset.primary.copy(alpha = 0.12f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    )
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) preset.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(16.dp),
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(preset.primary, preset.accent, preset.secondary)))
                                        .border(2.dp, Color.White, CircleShape),
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (s.isArabic) preset.labelAr else preset.labelFr,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        for (dotColor in listOf(preset.primary, preset.accent, preset.secondary, preset.emerald)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor),
                                            )
                                        }
                                    }
                                }
                                if (selected) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(preset.primary),
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(activePalette.primary.copy(alpha = 0.12f)),
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = activePalette.primary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(s.languageLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = language == "ar",
                            onClick = { onLanguageChange("ar") },
                            label = { Text("العربية") },
                        )
                        FilterChip(
                            selected = language == "fr",
                            onClick = { onLanguageChange("fr") },
                            label = { Text("Français") },
                        )
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(activePalette.emerald.copy(alpha = 0.12f)),
                        ) {
                            Icon(Icons.Default.DarkMode, contentDescription = null, tint = activePalette.emerald, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(s.darkModeLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Switch(checked = darkMode, onCheckedChange = onDarkModeChange)
                }
            }

            if (onPreviewOnboarding != null) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (s.isArabic) "شاشة البداية الترحيبية" else "Écran d’accueil",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (s.isArabic) "استعرض شرائح شاشة البداية المخصّصة من لوحة التحكم كما يراها الزائر الجديد." else "Prévisualisez les diapositives d’accueil configurées.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = onPreviewOnboarding,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(
                                text = if (s.isArabic) "معاينة شاشة البداية" else "Aperçu de l’écran de bienvenue",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(HarborTerracotta.copy(alpha = 0.12f)),
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = HarborTerracotta, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (s.isArabic) "التخزين المؤقت" else "Stockage temporaire",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                if (s.isArabic) "مسح الصور وملفات الخريطة المحفوظة مؤقتاً لتحرير المساحة" else "Libérer l’espace utilisé par les images et tuiles de carte",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (cacheNotice != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                cacheNotice!!,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                dz.chetaibi.guide.ui.components.clearImageMemoryCache()
                                withContext(Dispatchers.IO) {
                                    File(context.cacheDir, "osmdroid").deleteRecursively()
                                    File(context.cacheDir, "place_images").deleteRecursively()
                                }
                                cacheNotice = if (s.isArabic) "تم مسح البيانات المؤقتة بنجاح." else "Cache effacé avec succès."
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (s.isArabic) "مسح الذاكرة المؤقتة" else "Vider le cache")
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = TealDeep)
                        Spacer(Modifier.width(8.dp))
                        Text(s.privacyTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Text(s.privacyBody, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        if (s.isArabic) "دليل شطايبي — بوابة البلدية والسياحة لولاية عنابة." else "Chétaïbi — Portail communal et touristique, wilaya d’Annaba.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
        }
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
    }
}
