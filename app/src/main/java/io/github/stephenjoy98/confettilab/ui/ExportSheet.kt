package io.github.stephenjoy98.confettilab.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import io.github.stephenjoy98.common.haptics.Haptic
import io.github.stephenjoy98.common.haptics.rememberHaptic
import io.github.stephenjoy98.common.ui.ConnectedButtonGroup
import io.github.stephenjoy98.confettilab.R
import io.github.stephenjoy98.confettilab.data.Design
import io.github.stephenjoy98.confettilab.data.Export
import java.io.File
import io.github.stephenjoy98.common.ui.MaterialIcon

/**
 * Export: the design as Kotlin (paste into an app that uses Konfetti) or JSON (import it again here, or keep it),
 * to copy or to share as a file.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(design: Design, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    var kind by rememberSaveable { mutableIntStateOf(0) }
    val text = if (kind == 0) Export.kotlin(design) else Export.json(design)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Export ${design.name}", style = MaterialTheme.typography.headlineSmall)
            ConnectedButtonGroup(
                labels = listOf("Kotlin", "JSON"), selected = kind, onSelect = { kind = it },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                if (kind == 0) "Konfetti 2.0.5 code. Pass the list to KonfettiView(parties = …) and every confetti plays together."
                else "Everything in this design. Import it on the Saved page to edit it again.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(
                Modifier.fillMaxWidth().heightIn(max = 360.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(16.dp))
                    .verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(16.dp),
            ) {
                SelectionContainer {
                    Text(text, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 16.dp)) {
                Button(onClick = {
                    copy(context, text)
                    haptic(Haptic.CONFIRM)
                }) {
                    MaterialIcon(R.drawable.ic_content_copy, null, Modifier.size(18.dp))
                    Text("Copy", Modifier.padding(start = 8.dp))
                }
                FilledTonalButton(onClick = {
                    haptic(Haptic.TAP)
                    share(context, design, text, kotlin = kind == 0)
                }) {
                    MaterialIcon(R.drawable.ic_share, null, Modifier.size(18.dp))
                    Text("Share file", Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

private fun copy(context: Context, text: String) {
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Confetti", text))
}

/** Writes the export to the cache and opens the share sheet with it (FileProvider, see res/xml/file_paths.xml). */
private fun share(context: Context, design: Design, text: String, kotlin: Boolean) {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val file = File(dir, Export.fileName(design) + if (kotlin) ".kt" else ".json")
    file.writeText(text)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND)
        .setType(if (kotlin) "text/plain" else "application/json")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_SUBJECT, design.name)
        .putExtra(Intent.EXTRA_TEXT, text)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, "Share ${design.name}"))
}
