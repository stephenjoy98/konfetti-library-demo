package io.github.stephenjoy98.confettilab.ui

import io.github.stephenjoy98.common.winter.ProvideSnow
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stephenjoy98.common.theme.AppTheme
import io.github.stephenjoy98.confettilab.data.Prefs
import io.github.stephenjoy98.confettilab.data.ThemeMode

// The theme itself (colours, type, shapes, motion) lives in app-common's AppTheme, shared by every app by
// @stephenjoy98; this file only feeds it Confetti Lab's own settings.

/** Whether Confetti Lab is dark right now: Settings › Look and feel › Theme, with System following the phone. */
@Composable
fun isDarkTheme(): Boolean {
    val theme by Prefs.theme.collectAsStateWithLifecycle()
    return when (theme) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
}

/** Confetti Lab's theme: app-common's [AppTheme] with the "Colours from wallpaper" and "Material expressive" switches. */
@Composable
fun ConfettiLabTheme(dark: Boolean = isDarkTheme(), content: @Composable () -> Unit) {
    val dynamic by Prefs.dynamicColor.collectAsStateWithLifecycle()
    val expressive by Prefs.expressive.collectAsStateWithLifecycle()
    AppTheme(dark = dark, dynamicColor = dynamic, expressive = expressive) { ProvideSnow(content) }
}
