package com.example.tugasakhirml_deteksisampahplastik.ui.theme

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
    primary = EmeraldPrimaryDark,
    onPrimary = OnEmeraldDark,
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = OnEmeraldContainerDark,
    secondary = RiverTealSecondaryDark,
    onSecondary = OnRiverTealDark,
    secondaryContainer = RiverTealContainerDark,
    onSecondaryContainer = OnRiverTealContainerDark,
    tertiary = LeafTertiaryDark,
    onTertiary = OnLeafTertiaryDark,
    tertiaryContainer = LeafContainerDark,
    onTertiaryContainer = OnLeafContainerDark,
    background = BackgroundDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = AlertPlasticRed,
    errorContainer = AlertPlasticContainer,
    onErrorContainer = OnAlertPlasticContainer
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimaryLight,
    onPrimary = OnEmeraldLight,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = OnEmeraldContainerLight,
    secondary = RiverTealSecondaryLight,
    onSecondary = OnRiverTealLight,
    secondaryContainer = RiverTealContainerLight,
    onSecondaryContainer = OnRiverTealContainerLight,
    tertiary = LeafTertiaryLight,
    onTertiary = OnLeafTertiaryLight,
    tertiaryContainer = LeafContainerLight,
    onTertiaryContainer = OnLeafContainerLight,
    background = BackgroundLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = AlertPlasticRed,
    errorContainer = AlertPlasticContainer,
    onErrorContainer = OnAlertPlasticContainer
)

@Composable
fun TugasAkhirML_DeteksiSampahPlastikTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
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
