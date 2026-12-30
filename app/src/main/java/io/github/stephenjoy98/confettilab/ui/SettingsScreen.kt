package io.github.stephenjoy98.confettilab.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.ColumnScope
import io.github.stephenjoy98.common.ui.LocalDockInset
import io.github.stephenjoy98.common.haptics.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stephenjoy98.confettilab.BuildConfig
import io.github.stephenjoy98.confettilab.R
import io.github.stephenjoy98.confettilab.data.Prefs
import io.github.stephenjoy98.confettilab.data.ThemeMode
import io.github.stephenjoy98.common.localization.LocalizationTiles
import io.github.stephenjoy98.common.settings.*
import io.github.stephenjoy98.common.ui.PageScaffold

/** Settings: a short list of sections, each with a page of its own. app-common's [SettingsTree] decides their order. */
@Composable
fun SettingsScreen(onBack: () -> Unit, open: (Page) -> Unit) {
    val framesTried by Prefs.framesTried.collectAsStateWithLifecycle()
    PageScaffold("Settings", onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            SettingsTree(
                "Confetti Lab", BuildConfig.VERSION_NAME, updateStatus(), updateWaiting(),
                onLook = { open(Page.Look) }, onUpdates = { open(Page.Updates) }, onAbout = { open(Page.About) },
                onLocalization = { open(Page.Localization) },
            ) {
                group { section(R.drawable.ic_image, "Picture frames", "Try the picture picker", new = !framesTried) { open(Page.Frames) } }
            }
            Spacer(Modifier.height(24.dp + LocalDockInset.current))
        }
    }
}

/** A page inside Settings: a title, a back arrow and tiles that scroll. */
@Composable
fun SettingsPage(title: String, onBack: () -> Unit, snackbar: SnackbarHostState? = null, content: @Composable ColumnScope.() -> Unit) =
    PageScaffold(title, onBack, snackbar) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp), content = content)
    }

/** Localization: app-common's tiles. The choices can be the same in all my apps on the phone. */
@Composable
fun LocalizationScreen(onBack: () -> Unit) = SettingsPage("Localization", onBack) { LocalizationTiles("Confetti Lab") }

/** Look and feel: app-common's tiles, the same in every app. */
@Composable
fun LookScreen(onBack: () -> Unit) = SettingsPage("Look and feel", onBack) {
    val theme by Prefs.theme.collectAsStateWithLifecycle()
    val wallpaper by Prefs.dynamicColor.collectAsStateWithLifecycle()
    val expressive by Prefs.expressive.collectAsStateWithLifecycle()
    SettingsGroup(null) {
        lookTiles(
            ThemeOption.valueOf(theme.name), { Prefs.setTheme(ThemeMode.valueOf(it.name)) },
            wallpaper, Prefs::setDynamicColor, expressive, Prefs::setExpressive,
        )
    }
}
