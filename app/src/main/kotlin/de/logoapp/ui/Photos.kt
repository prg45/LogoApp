package de.logoapp.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/** Loading, rotating and cropping photos for the parent area. */
object Photos {
    /** Size of stored photos (square, in pixels): sharp on the largest picture tiles, small on disk. */
    const val SIZE = 512
    private const val MAX_DECODE = 2048

    /** A fresh file the camera app can write to, and its shareable address. */
    fun cameraTarget(context: Context): Uri {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "photo.jpg").apply { delete() }
        return FileProvider.getUriForFile(context, "${context.packageName}.photos", file)
    }

    /** Decodes a picture (turned upright, at most 2048 px on its longer side). */
    fun load(context: Context, uri: Uri): Bitmap? = runCatching {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longer = max(info.size.width, info.size.height)
            if (longer > MAX_DECODE) decoder.setTargetSampleSize(ceil(longer / MAX_DECODE.toDouble()).toInt())
        }
    }.getOrNull()

    fun rotate(bitmap: Bitmap): Bitmap =
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(90f) }, true)

    /** Cuts the square at ([left], [top]) with side [side] (bitmap pixels) and scales it to [SIZE]. */
    fun crop(bitmap: Bitmap, left: Float, top: Float, side: Float): Bitmap {
        val s = side.roundToInt().coerceIn(1, minOf(bitmap.width, bitmap.height))
        val x = left.roundToInt().coerceIn(0, bitmap.width - s)
        val y = top.roundToInt().coerceIn(0, bitmap.height - s)
        val square = Bitmap.createBitmap(bitmap, x, y, s, s)
        return Bitmap.createScaledBitmap(square, SIZE, SIZE, true)
    }
}
