package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MarkoKingTheme(
    darkTheme: Boolean = true,
    networkMode: String = "jazz_tv",
    content: @Composable () -> Unit
) {
    val activeAccent = when {
        !darkTheme -> StudioBlue
        networkMode == "zong_tv" -> ZongLime
        networkMode == "jazz_tv" -> JazzMagenta
        else -> ElectricCyan
    }

    val darkScheme = darkColorScheme(
        primary = activeAccent,
        onPrimary = Color.Black,
        primaryContainer = activeAccent.copy(alpha = 0.16f),
        onPrimaryContainer = activeAccent,
        secondary = ElectricCyan,
        onSecondary = Color.Black,
        secondaryContainer = CyanContainer,
        onSecondaryContainer = ElectricCyan,
        tertiary = NeonAmber,
        onTertiary = Color.Black,
        background = ObsidianDeep,
        onBackground = TextPrimaryDark,
        surface = SlateSurface,
        onSurface = TextPrimaryDark,
        surfaceVariant = SlateSurfaceVariant,
        onSurfaceVariant = TextSecondaryDark,
        outline = SlateBorder,
        error = CrimsonAlert,
        onError = Color.White
    )

    val lightScheme = lightColorScheme(
        primary = activeAccent,
        onPrimary = Color.White,
        primaryContainer = activeAccent.copy(alpha = 0.12f),
        onPrimaryContainer = activeAccent,
        secondary = StudioBlue,
        onSecondary = Color.White,
        tertiary = NeonAmber,
        onTertiary = Color.Black,
        background = LightBackground,
        onBackground = TextPrimaryLight,
        surface = LightSurface,
        onSurface = TextPrimaryLight,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = TextSecondaryLight,
        outline = LightBorder,
        error = CrimsonAlert,
        onError = Color.White
    )

    MaterialTheme(
        colorScheme = if (darkTheme) darkScheme else lightScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
