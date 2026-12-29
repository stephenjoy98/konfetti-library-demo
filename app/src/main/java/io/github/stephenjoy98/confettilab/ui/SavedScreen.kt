package io.github.stephenjoy98.confettilab.ui

import android.content.ClipboardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stephenjoy98.common.haptics.Haptic
import io.github.stephenjoy98.common.haptics.Haptics
import io.github.stephenjoy98.common.haptics.tapped
import io.github.stephenjoy98.common.settings.tileShape
import io.github.stephenjoy98.common.settings.tileSubtitleColor
import io.github.stephenjoy98.common.theme.LocalExpressive
import io.github.stephenjoy98.confettilab.R
import io.github.stephenjoy98.confettilab.data.Design
import io.github.stephenjoy98.confettilab.data.Designs
import kotlinx.coroutines.launch
import io.github.stephenjoy98.common.ui.MaterialIcon
import io.github.stephenjoy98.common.ui.TipIconButton
import io.github.stephenjoy98.common.ui.WideAlertDialog
import io.github.stephenjoy98.common.ui.EmptyState
import io.github.stephenjoy98.common.ui.PageScaffold

/**
 * Saved designs: open one on the editor, or delete it. Import brings in a design exported as JSON, from a file or
 * from the clipboard.
 */
@Composable
fun SavedScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val saved by Designs.saved.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var deleting by remember { mutableStateOf<Design?>(null) }

    fun imported(text: String?) {
        val design = text?.let(Design::parse)
        if (design == null) {
            Haptics.play(Haptic.REJECT)
            scope.launch { snackbar.showSnackbar("That isn't a Confetti Lab design") }
        } else {
            Designs.save(design)
            Designs.setCurrent(design)
            Haptics.play(Haptic.DONE)
            onBack()
        }
    }

    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) imported(runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() }.getOrNull())
    }

    val outer = if (LocalExpressive.current) 24.dp else 16.dp
    PageScaffold("Saved designs", onBack, snackbar = snackbar) { padding ->
        LazyColumn(
            contentPadding = padding,
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        ) {
            item {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = tapped { pickFile.launch(arrayOf("application/json", "text/plain", "*/*")) }) {
                        MaterialIcon(R.drawable.ic_file_upload, null, Modifier.size(18.dp))
                        Text("Import file", Modifier.padding(start = 8.dp))
                    }
                    FilledTonalButton(onClick = tapped {
                        val clip = context.getSystemService(ClipboardManager::class.java).primaryClip
                        imported(clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString())
                    }) {
                        MaterialIcon(R.drawable.ic_content_paste, null, Modifier.size(18.dp))
                        Text("Paste JSON", Modifier.padding(start = 8.dp))
                    }
                }
            }
            if (saved.isEmpty()) item {
                EmptyState(
                    R.drawable.ic_inventory_2, "Nothing saved yet",
                    "Tap Save on the editor to keep a design here.",
                    Modifier.padding(top = 48.dp),
                )
            }
            itemsIndexed(saved, key = { _, d -> d.name }) { i, d ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 2.dp).clip(tileShape(i, saved.size, outer))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .clickable { Haptics.play(Haptic.SELECT); Designs.setCurrent(d); onBack() }
                        .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Swatches(d)
                    Column(Modifier.weight(1f).padding(start = 16.dp)) {
                        Text(d.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            d.confettis.joinToString(" · ") { it.name },
                            style = MaterialTheme.typography.bodyMedium, color = tileSubtitleColor(), maxLines = 1,
                        )
                    }
                    TipIconButton(R.drawable.ic_delete, "Delete ${d.name}", { Haptics.play(Haptic.WARNING); deleting = d })
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    deleting?.let { d ->
        WideAlertDialog(
            onDismiss = { deleting = null },
            title = "Delete ${d.name}?",
            confirm = { TextButton(onClick = { Designs.delete(d); Haptics.play(Haptic.REJECT); deleting = null }) { Text("Delete") } },
            dismiss = { TextButton(onClick = tapped { deleting = null }) { Text("Cancel") } },
        )
    }
}

/** A few of the design's colours, overlapping. */
@Composable
private fun Swatches(d: Design) {
    val colors = d.confettis.flatMap { it.colors }.distinct().take(4)
    Box(Modifier.size(width = 40.dp + 12.dp * (colors.size - 1).coerceAtLeast(0), height = 40.dp)) {
        colors.forEachIndexed { i, c ->
            Box(Modifier.padding(start = 12.dp * i).size(40.dp).clip(CircleShape).background(Color(c)))
        }
    }
}
