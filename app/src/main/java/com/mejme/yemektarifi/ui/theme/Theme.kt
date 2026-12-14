package com.mejme.yemektarifi.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mejme.yemektarifi.domain.model.Difficulty

// =====================================================================
// RENKLER: sıcak, mutfak hissi veren kiremit + zeytin yeşili + safran
// =====================================================================
private val Light = lightColorScheme(
    primary = Color(0xFFB5442C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBD1),
    onPrimaryContainer = Color(0xFF3B0900),
    secondary = Color(0xFF4F7A2E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7EBC2),
    onSecondaryContainer = Color(0xFF112000),
    tertiary = Color(0xFFB7791F),
    tertiaryContainer = Color(0xFFFFE3B0),
    onTertiaryContainer = Color(0xFF2B1700),
    background = Color(0xFFFFF8F2),
    onBackground = Color(0xFF231A16),
    surface = Color(0xFFFFF8F2),
    onSurface = Color(0xFF231A16),
    surfaceVariant = Color(0xFFF3E3D9),
    onSurfaceVariant = Color(0xFF53433D),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFF1E8),
    surfaceContainer = Color(0xFFFBEAE0),
    surfaceContainerHigh = Color(0xFFF5E2D6),
    surfaceContainerHighest = Color(0xFFEFDBCF),
    outlineVariant = Color(0xFFE0C9BE)
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFFB4A1),
    onPrimary = Color(0xFF5F1505),
    primaryContainer = Color(0xFF8E2D17),
    onPrimaryContainer = Color(0xFFFFDBD1),
    secondary = Color(0xFFB4D39A),
    onSecondary = Color(0xFF213600),
    secondaryContainer = Color(0xFF375218),
    onSecondaryContainer = Color(0xFFD7EBC2),
    tertiary = Color(0xFFF5BE6A),
    tertiaryContainer = Color(0xFF5C3F00),
    onTertiaryContainer = Color(0xFFFFE3B0),
    background = Color(0xFF1A1210),
    onBackground = Color(0xFFF1DFD8),
    surface = Color(0xFF1A1210),
    onSurface = Color(0xFFF1DFD8),
    surfaceVariant = Color(0xFF53433D),
    onSurfaceVariant = Color(0xFFD8C2B9),
    surfaceContainerLowest = Color(0xFF140D0B),
    surfaceContainerLow = Color(0xFF231A16),
    surfaceContainer = Color(0xFF271E1A),
    surfaceContainerHigh = Color(0xFF322824),
    surfaceContainerHighest = Color(0xFF3D332E),
    outlineVariant = Color(0xFF53433D)
)

// Mutfakta uzaktan da okunabilsin diye gövde yazıları biraz büyük
private val AppTypography = Typography().let { t ->
    t.copy(
        bodyLarge = t.bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp),
        bodyMedium = t.bodyMedium.copy(fontSize = 16.sp, lineHeight = 23.sp),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.Bold),
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.Bold),
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Bold)
    )
}

@Composable
fun YemekTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        typography = AppTypography,
        content = content
    )
}

/** Zorluk rozetinin rengi */
fun Difficulty.color(): Color = when (this) {
    Difficulty.COK_KOLAY -> Color(0xFF2E7D32)
    Difficulty.KOLAY -> Color(0xFF1565C0)
    Difficulty.ORTA -> Color(0xFFE65100)
    Difficulty.ZOR -> Color(0xFFB71C1C)
}

/** Teknik bağlantılarının yazı stili (farklı renk + altı çizili) */
val TechniqueLinkStyle: TextStyle
    @Composable get() = TextStyle(color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
