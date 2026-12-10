package com.konexao.promptbuilder.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = KonexaoPrimaryDark,
    onPrimary = KonexaoOnPrimaryDark,
    primaryContainer = KonexaoPrimaryContainerDark,
    secondary = KonexaoSecondaryDark,
    background = KonexaoBackgroundDark,
    surface = KonexaoSurfaceDark
)

private val LightColorScheme = lightColorScheme(
    primary = KonexaoPrimaryLight,
    onPrimary = KonexaoOnPrimaryLight,
    primaryContainer = KonexaoPrimaryContainerLight,
    secondary = KonexaoSecondaryLight,
    background = KonexaoBackgroundLight,
    surface = KonexaoSurfaceLight
)

@Composable
fun KonexaoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
