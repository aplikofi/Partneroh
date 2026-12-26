package com.personalvault.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = FocusEmerald,
    onPrimary = OnPrimaryMint,
    primaryContainer = PrimaryMintContainer,
    onPrimaryContainer = OnPrimaryMintContainer,
    secondary = TacticalAmber,
    onSecondary = DeepObsidian,
    secondaryContainer = ElevatedSteel,
    onSecondaryContainer = CrispWhite,
    background = DeepObsidian,
    onBackground = CrispWhite,
    surface = SlateGraphite,
    onSurface = CrispWhite,
    surfaceVariant = ElevatedSteel,
    onSurfaceVariant = SlateGray,
    outline = BorderOutline,
    outlineVariant = BorderOutline,
    error = ExpenseRed,
    onError = CrispWhite,
    surfaceContainerLowest = DeepObsidian,
    surfaceContainerLow = SlateGraphite,
    surfaceContainer = SlateGraphite,
    surfaceContainerHigh = ElevatedSurface,
    surfaceContainerHighest = ElevatedSurface
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF00A896),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCF5EE),
    onPrimaryContainer = Color(0xFF003831),
    secondary = TacticalAmber,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7EAF2),
    onSecondaryContainer = Color(0xFF11131A),
    background = Color(0xFFF5F7FA),
    onBackground = Color(0xFF11131A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF11131A),
    surfaceVariant = Color(0xFFE7EAF2),
    onSurfaceVariant = Color(0xFF5A6072),
    outline = Color(0xFFD5DAE6),
    outlineVariant = Color(0xFFD5DAE6),
    error = ExpenseRed,
    onError = Color.White,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F7FA),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE7EAF2),
    surfaceContainerHighest = Color(0xFFDDE2EE)
)

@Composable
fun PersonalVaultTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            window?.let {
                it.statusBarColor = colorScheme.background.toArgb()
                it.navigationBarColor = colorScheme.background.toArgb()
                val insetsController = WindowCompat.getInsetsController(it, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
