package io.github.stephenjoy98.confettilab.ui

import io.github.stephenjoy98.confettilab.R
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.AnimatedVisibility
import io.github.stephenjoy98.common.theme.spatialSpring
import io.github.stephenjoy98.common.ui.dockInset
import io.github.stephenjoy98.common.ui.LocalDockInset
import io.github.stephenjoy98.common.ui.DockTab
import io.github.stephenjoy98.common.ui.AppDock
import io.github.stephenjoy98.common.changelog.WhatsNewSheet
import io.github.stephenjoy98.common.ui.PredictiveBackPages
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.IntOffset
import io.github.stephenjoy98.common.theme.effectsSpring
import io.github.stephenjoy98.common.theme.LocalExpressive
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import io.github.stephenjoy98.confettilab.BuildConfig
import io.github.stephenjoy98.common.changelog.Changelog
import io.github.stephenjoy98.confettilab.data.Prefs
import io.github.stephenjoy98.common.changelog.Release
import io.github.stephenjoy98.confettilab.update.UpdateWorker
import io.github.stephenjoy98.confettilab.update.Updater
import androidx.lifecycle.lifecycleScope
import io.github.stephenjoy98.common.sharing.SharedSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Every page above the home screen. The app keeps a stack of these (see [App]); each page has a string [key] so the
 * stack survives the activity being recreated. To add a page: add a case here, in [key], in [fromKey], and in the
 * `when` inside [App].
 */
sealed interface Page {
    data object Settings : Page
    data object Look : Page
    data object About : Page
    data object Changelog : Page
    data object Features : Page
    data object Updates : Page

    /** How dates are written, the same in all my apps. */
    data object Localization : Page

    /** Tries app-common's picture picker in its three shapes. */
    data object Frames : Page

    /** Saved designs, with import. */
    data object Saved : Page

    /** The design full screen: tap anywhere to fire. */
    data object Stage : Page

    fun key(): String = when (this) {
        Settings -> "settings"
        Look -> "look"
        About -> "about"
        Changelog -> "changelog"
        Features -> "features"
        Updates -> "updates"
        Localization -> "localization"
        Frames -> "frames"
        Saved -> "saved"
        Stage -> "stage"
    }

    companion object {
        fun fromKey(key: String): Page? =
            listOf(Settings, Look, About, Changelog, Features, Updates, Localization, Frames, Saved, Stage).firstOrNull { it.key() == key }
    }
}

class MainActivity : ComponentActivity() {
    private var stoppedAt = 0L
    private val requested = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) requested.value = intent?.getStringExtra(EXTRA_OPEN)
        setContent {
            ConfettiLabTheme {
                Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                    App(requested.value) { requested.value = null }
                    // The winter theme's snow falls in front of everything (app-common; off outside December to February).
                    io.github.stephenjoy98.common.winter.Snowfall()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        requested.value = intent.getStringExtra(EXTRA_OPEN)
    }

    override fun onResume() {
        super.onResume()
        Updater.inForeground = true
        // An update still "installing" when you come back means Android's confirmation was missed: offer it again.
        if (Updater.resumeMissedInstall()) UpdatePrompt.offeredThisSession = false
    }

    override fun onPause() {
        super.onPause()
        Updater.inForeground = false
    }

    override fun onStart() {
        super.onStart()
        // Back after a while away counts as opening the app again: a new version may be offered once more.
        if (stoppedAt > 0 && System.currentTimeMillis() - stoppedAt > NEW_SESSION_AFTER_MS) UpdatePrompt.offeredThisSession = false
        UpdateWorker.runNow(this)
        // A date format chosen in another of my apps since then.
        lifecycleScope.launch { SharedSettings.pull(this@MainActivity) }
    }

    override fun onStop() {
        super.onStop()
        stoppedAt = System.currentTimeMillis()
        // An update downloaded while you were using the app installs once you leave it.
        if (Prefs.autoUpdate.value) {
            val app = applicationContext
            CoroutineScope(Dispatchers.IO).launch { Updater.installIfWaiting(app) }
        }
    }

    companion object {
        const val EXTRA_OPEN = "open"
        const val OPEN_UPDATES = "updates"
        private const val NEW_SESSION_AFTER_MS = 30 * 60_000L

        /** A tap target for notifications; each page gets its own request code so their intents stay distinct. */
        fun openIntent(context: Context, page: String?): PendingIntent {
            val intent = Intent(context, MainActivity::class.java)
                .setAction("open.${page ?: "app"}")
                .apply { if (page != null) putExtra(EXTRA_OPEN, page) }
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            return PendingIntent.getActivity(context, (page ?: "app").hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
    }
}

private val stackSaver = listSaver<SnapshotStateList<Page>, String>(
    save = { list -> list.map { it.key() } },
    restore = { keys -> mutableStateListOf<Page>().apply { addAll(keys.mapNotNull(Page::fromKey)) } },
)

@Composable
private fun App(requested: String?, onHandled: () -> Unit) {
    val context = LocalContext.current
    val stack = rememberSaveable(saver = stackSaver) { mutableStateListOf() }
    var popping by remember { mutableStateOf(false) }
    var whatsNew by remember { mutableStateOf<List<Release>?>(null) }
    // Keeps each page's saved state (filter, search, scroll) while it's in the stack, so coming back restores it.
    val saved = rememberSaveableStateHolder()

    fun open(page: Page) {
        popping = false
        if (stack.lastOrNull() != page) stack.add(page)
    }

    fun pop() {
        popping = true
        if (stack.isNotEmpty()) {
            val gone = stack.removeAt(stack.lastIndex)
            if (gone !in stack) saved.removeState(gone.key())
        }
    }

    LaunchedEffect(requested) {
        val target = when (requested) {
            MainActivity.OPEN_UPDATES -> Page.Updates
            else -> null
        }
        if (target != null) {
            stack.toList().forEach { saved.removeState(it.key()) }
            stack.clear()
            open(target)
        }
        if (requested != null) onHandled()
    }
    LaunchedEffect(Unit) {
        val last = Prefs.lastSeenVersion
        if (last != null && last != BuildConfig.VERSION_NAME) {
            whatsNew = Changelog.whatsNew(Changelog.load(context), last, BuildConfig.VERSION_NAME).ifEmpty { null }
        }
        Prefs.lastSeenVersion = BuildConfig.VERSION_NAME
    }


    // The pages, with Material 3 expressive motion and predictive back (app-common): the back gesture shrinks the
    // page over the one it goes back to.
    // The pages leave room at the bottom for the dock (app-common), which floats over them.
    CompositionLocalProvider(LocalDockInset provides dockInset()) {
        PredictiveBackPages(
            current = stack.lastOrNull(),
            previous = stack.getOrNull(stack.size - 2),
            canGoBack = stack.isNotEmpty(),
            backwards = popping,
            onBack = ::pop,
        ) { page ->
            Box(Modifier.fillMaxSize()) {
                Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                    saved.SaveableStateProvider(page?.key() ?: "home") {
                        when (page) {
                            null -> EditorScreen(::open)
                            Page.Settings -> SettingsScreen(::pop, ::open)
                            Page.Look -> LookScreen(::pop)
                            Page.About -> AboutScreen(::pop, ::open)
                            Page.Changelog -> ChangelogScreen(::pop)
                            Page.Features -> FeaturesScreen(::pop)
                            Page.Updates -> UpdatesScreen(::pop)
                            Page.Localization -> LocalizationScreen(::pop)
                            Page.Frames -> FramesScreen(::pop)
                            Page.Saved -> SavedScreen(::pop)
                            Page.Stage -> StageScreen(::pop)
                        }
                    }
                }
            }
        }
    }
    // app-common's dock, the same in every app: Editor on the left, Settings on the right. It shows on the first page
    // and on Settings; the pages opened from them have a back arrow instead.
    val onSettings = stack.lastOrNull() == Page.Settings
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible = stack.isEmpty() || onSettings,
            enter = slideInVertically(spatialSpring()) { it } + fadeIn(effectsSpring()),
            exit = slideOutVertically(spatialSpring()) { it } + fadeOut(effectsSpring()),
        ) {
            AppDock(
                home = DockTab("Editor", R.drawable.ic_celebration),
                settings = DockTab("Settings", R.drawable.ic_settings),
                selected = if (onSettings) 1 else 0,
                onSelect = { i ->
                    if (i == 0) while (stack.isNotEmpty()) pop()
                    else if (!onSettings) { while (stack.isNotEmpty()) pop(); open(Page.Settings) }
                },
            )
        }
    }

    whatsNew?.let { WhatsNewSheet(it) { whatsNew = null } }
    // A newer version slides up on the home screen, once per session, never over What's new.
    UpdateSheet(onHome = stack.isEmpty() && whatsNew == null)
}
