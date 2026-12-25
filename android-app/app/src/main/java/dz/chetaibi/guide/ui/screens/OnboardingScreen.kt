package dz.chetaibi.guide.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import dz.chetaibi.guide.R
import dz.chetaibi.guide.ui.i18n.AppStrings
import dz.chetaibi.guide.ui.theme.HarborTerracotta

@Composable
fun OnboardingScreen(
    language: String,
    s: AppStrings,
    onLanguageChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.chetaibi_hero_baie),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0A2E36).copy(alpha = 0.25f), Color(0xFF0A2E36).copy(alpha = 0.94f))
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(selected = language == "ar", onClick = { onLanguageChange("ar") }, label = { Text("العربية") })
                FilterChip(selected = language == "fr", onClick = { onLanguageChange("fr") }, label = { Text("Français") })
            }
            Text(s.onboardingTitle1, style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Text(s.onboardingBody1, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.9f))
            Text(s.onboardingBody2, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD4EEF2))
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onDone,
                colors = ButtonDefaults.buttonColors(containerColor = HarborTerracotta),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(s.startExploring, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
