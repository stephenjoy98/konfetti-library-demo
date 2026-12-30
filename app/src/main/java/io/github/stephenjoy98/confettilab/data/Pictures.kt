package io.github.stephenjoy98.confettilab.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import kotlin.math.max
import kotlin.math.roundToInt

/** Pictures for the Picture frames page: a drawing to start with, or one of the person's own. */
object Pictures {
    /** The longer side a picture is read at: enough for the largest result, and small enough for the memory. */
    private const val LONG_SIDE = 1600

    /** A ball in front of mountains, 4 to 3. The ball isn't in the middle, so there is something to line up. */
    fun drawing(): Bitmap {
        val out = Bitmap.createBitmap(LONG_SIDE, LONG_SIDE * 3 / 4, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.scale(LONG_SIDE / 600f, LONG_SIDE / 600f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        fun colour(c: Long) = paint.apply { color = c.toInt() }
        canvas.drawColor(0xFF7DB4D8.toInt())
        canvas.drawCircle(470f, 90f, 42f, colour(0xFFFFE18A))
        canvas.drawPath(Path().apply { moveTo(0f, 330f); lineTo(150f, 150f); lineTo(270f, 290f); lineTo(380f, 180f); lineTo(600f, 350f); lineTo(600f, 450f); lineTo(0f, 450f); close() }, colour(0xFF4F7D5C))
        canvas.drawPath(Path().apply { moveTo(0f, 390f); quadTo(160f, 330f, 320f, 380f); quadTo(480f, 430f, 600f, 370f); lineTo(600f, 450f); lineTo(0f, 450f); close() }, colour(0xFF35583F))
        canvas.drawCircle(300f, 250f, 62f, colour(0xFFE8574F))
        canvas.drawCircle(280f, 232f, 14f, colour(0x99FFFFFF))
        return out
    }

    /** Reads the picture at [uri] the right way up and not larger than needed; null if it can't be read. Call it off the main thread. */
    fun read(context: Context, uri: Uri): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= 28) ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            // Drawn into another bitmap later, which a hardware bitmap can't be.
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val k = LONG_SIDE.toFloat() / max(info.size.width, info.size.height)
            if (k < 1) decoder.setTargetSize((info.size.width * k).roundToInt().coerceAtLeast(1), (info.size.height * k).roundToInt().coerceAtLeast(1))
        } else readOld(context, uri)
    }.getOrNull()

    /** Android 8: BitmapFactory leaves a photo lying as the camera held it, so it's turned by its EXIF note. */
    private fun readOld(context: Context, uri: Uri): Bitmap? {
        fun <T> open(use: (java.io.InputStream) -> T): T? = context.contentResolver.openInputStream(uri)?.use(use)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= LONG_SIDE) sample *= 2
        val picture = open { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return null
        val turn = when (open { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 0) }) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return picture
        }
        return Bitmap.createBitmap(picture, 0, 0, picture.width, picture.height, Matrix().apply { postRotate(turn) }, true)
    }
}
