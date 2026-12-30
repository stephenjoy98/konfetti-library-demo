package io.github.stephenjoy98.confettilab.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.stephenjoy98.common.crop.CropShape
import io.github.stephenjoy98.common.crop.CropWords
import io.github.stephenjoy98.common.crop.PictureCropSheet
import io.github.stephenjoy98.common.haptics.Haptic
import io.github.stephenjoy98.common.haptics.Haptics
import io.github.stephenjoy98.common.settings.SettingsGroup
import io.github.stephenjoy98.common.settings.section
import io.github.stephenjoy98.confettilab.R
import io.github.stephenjoy98.confettilab.data.Pictures
import io.github.stephenjoy98.confettilab.data.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The frames to try: app-common's three kinds of [CropShape], each with what it's for. */
private enum class Frame(@DrawableRes val icon: Int, val label: String, val use: String, val shape: CropShape) {
    SQUARE(R.drawable.ic_crop_square, "Square", "As in MedicRx", CropShape.Square),
    CIRCLE(R.drawable.ic_radio_button_unchecked, "Circle", "For contact pictures, as in Mycopi", CropShape.Circle),
    RECTANGLE(R.drawable.ic_crop_landscape, "Rectangle", "4 to 3, as recipe covers", CropShape.Rectangle(4f, 3f)),
}

/** What the page has in hand. Outside the page, so turning the phone or folding it doesn't lose the picture; gone when the app closes. */
private object Tried {
    var own by mutableStateOf<Bitmap?>(null)
    var result by mutableStateOf<Pair<Frame, Bitmap>?>(null)
}

/** Picture frames: tries app-common's [PictureCropSheet] in each shape, on a drawing or a picture of one's own. Nothing is saved. */
@Composable
fun FramesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var frame by rememberSaveable { mutableStateOf<Frame?>(null) }
    val picture = Tried.own ?: remember { Pictures.drawing() }
    // Android's own photo picker: the app only ever sees the picture that is chosen, so it needs no permission.
    val pick = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val read = withContext(Dispatchers.IO) { Pictures.read(context, uri) }
            if (read != null) { Tried.own = read; Tried.result = null }
            else { Haptics.play(context, Haptic.REJECT); snackbar.showSnackbar("Couldn't read that picture") }
        }
    }

    // What came out is below the frames, off a small screen: a new result is scrolled into view.
    val intoView = remember { BringIntoViewRequester() }
    var fresh by remember { mutableStateOf(false) }
    LaunchedEffect(Tried.result) { if (fresh) { fresh = false; intoView.bringIntoView() } }

    SettingsPage("Picture frames", onBack, snackbar) {
        SettingsGroup(null) {
            section(R.drawable.ic_image, "Picture", if (Tried.own == null) "A drawing · tap to pick your own" else "Your own · tap to pick another") {
                pick.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
            }
        }
        SettingsGroup("Fit it in") { for (f in Frame.entries) section(f.icon, f.label, f.use) { frame = f } }
        Tried.result?.let { (f, out) ->
            SettingsGroup("What came out", Modifier.bringIntoViewRequester(intoView)) {
                tile {
                    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            out.asImageBitmap(), "The picture that came out",
                            Modifier.widthIn(max = 300.dp).fillMaxWidth().aspectRatio(out.width / out.height.toFloat()).clip(if (f == Frame.CIRCLE) CircleShape else RoundedCornerShape(24.dp)),
                        )
                        Text(
                            "${f.label} · ${out.width} x ${out.height} pixels", Modifier.padding(top = 10.dp),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        // Contacts and the like round a picture themselves and want the corners too, so CropShape.Circle keeps them.
                        if (f == Frame.CIRCLE) Text(
                            "The file keeps its corners: the app that shows it makes it round", Modifier.padding(top = 2.dp), textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    frame?.let { f ->
        var out by remember(f) { mutableStateOf<Bitmap?>(null) }
        PictureCropSheet(
            picture, onDismiss = { frame = null }, onUse = { out = it },
            onDone = { out?.let { fresh = true; Tried.result = f to it }; Prefs.setFramesTried(); frame = null },
            shape = f.shape, longSide = 1080, words = CropWords(cancel = "Cancel"),
            // A contact's picture has to fill its circle.
            mayShrink = f != Frame.CIRCLE,
        )
    }
}
