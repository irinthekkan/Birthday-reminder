package com.irinthekkan.birthdayreminder.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.irinthekkan.birthdayreminder.data.model.EventType

val BirthdayColor = Color(0xFFD81B60)
val BirthdayContainerLight = Color(0xFFFCE4EC)
val BirthdayContainerDark = Color(0xFF4A1229)

val AnniversaryColor = Color(0xFF3949AB)
val AnniversaryContainerLight = Color(0xFFE8EAF6)
val AnniversaryContainerDark = Color(0xFF1A204C)

val SpecialDateColor = Color(0xFF00897B)
val SpecialDateContainerLight = Color(0xFFE0F2F1)
val SpecialDateContainerDark = Color(0xFF0D3833)

private val LightColors = lightColorScheme(
    primary = Color(0xFF6750A4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF625B71),
    secondaryContainer = Color(0xFFE8DEF8),
    tertiary = Color(0xFFD81B60),
    background = Color(0xFFFDFBFF),
    surface = Color(0xFFFDFBFF),
    surfaceVariant = Color(0xFFF3EDF7)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = Color(0xFFCCC2DC),
    secondaryContainer = Color(0xFF4A4458),
    tertiary = Color(0xFFF48FB1),
    background = Color(0xFF141218),
    surface = Color(0xFF141218),
    surfaceVariant = Color(0xFF2B2930)
)

@Composable
fun BirthdayReminderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

fun EventType.accentColor(): Color = when (this) {
    EventType.BIRTHDAY -> BirthdayColor
    EventType.ANNIVERSARY -> AnniversaryColor
    EventType.SPECIAL_DATE -> SpecialDateColor
}

@Composable
fun EventType.containerColor(): Color {
    val dark = isSystemInDarkTheme()
    return when (this) {
        EventType.BIRTHDAY -> if (dark) BirthdayContainerDark else BirthdayContainerLight
        EventType.ANNIVERSARY -> if (dark) AnniversaryContainerDark else AnniversaryContainerLight
        EventType.SPECIAL_DATE -> if (dark) SpecialDateContainerDark else SpecialDateContainerLight
    }
}
