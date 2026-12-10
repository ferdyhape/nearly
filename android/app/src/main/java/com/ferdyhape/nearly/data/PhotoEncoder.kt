package com.ferdyhape.nearly.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Where a picked photo is scaled to and which square is cut from it. */
data class PhotoGeometry(
    val scaledWidth: Int,
    val scaledHeight: Int,
    val cropX: Int,
    val cropY: Int,
    val cropSize: Int,
)

/** Pure sizing rule: scale so the short side is [PHOTO_SIDE_PX] (never up), then crop the centre square. */
fun photoGeometry(
    width: Int,
    height: Int,
): PhotoGeometry {
    val scale = min(1f, PHOTO_SIDE_PX.toFloat() / min(width, height))
    val w = max(1, (width * scale).roundToInt())
    val h = max(1, (height * scale).roundToInt())
    val side = min(w, h)
    return PhotoGeometry(w, h, (w - side) / 2, (h - side) / 2, side)
}

const val PHOTO_SIDE_PX = 256
private const val JPEG_QUALITY = 85

/**
 * Turns a photo picked with the system photo picker into the small square
 * JPEG the server accepts (PRD 01 US2). [ImageDecoder] applies the photo's
 * rotation for us.
 */
@Singleton
class PhotoEncoder
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        /** Returns the JPEG bytes, or null if the file cannot be read as an image. */
        fun encode(uri: Uri): ByteArray? =
            runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                val decoded =
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        val geometry = photoGeometry(info.size.width, info.size.height)
                        decoder.setTargetSize(geometry.scaledWidth, geometry.scaledHeight)
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                val g = photoGeometry(decoded.width, decoded.height)
                val square = Bitmap.createBitmap(decoded, g.cropX, g.cropY, g.cropSize, g.cropSize)
                ByteArrayOutputStream().use { out ->
                    square.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                    out.toByteArray()
                }
            }.getOrNull()
    }
