package com.ferdyhape.nearly.ui.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.Typeface
import com.ferdyhape.nearly.ui.profile.initialsOf

private const val MARKER_DP = 44f
private const val RING_DP = 3f
private const val INITIAL_TEXT_RATIO = 0.4f
internal const val MARKER_RADIUS_DP = MARKER_DP / 2

/**
 * The partner's pin: their photo (centre-cropped) or their initials on the brand colour, inside a white ring.
 * Drawn once per name or photo change and handed to the map as an image.
 */
internal fun avatarMarker(
    name: String,
    photo: Bitmap?,
    color: Int,
    density: Float,
): Bitmap {
    val size = (MARKER_DP * density).toInt()
    val ring = RING_DP * density
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    bitmap.density = (density * android.util.DisplayMetrics.DENSITY_DEFAULT).toInt()
    val canvas = Canvas(bitmap)
    val center = size / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = Color.WHITE
    canvas.drawCircle(center, center, center, paint)
    val inner = center - ring
    if (photo != null) {
        canvas.save()
        canvas.clipPath(Path().apply { addCircle(center, center, inner, Path.Direction.CW) })
        val side = minOf(photo.width, photo.height)
        val src = Rect((photo.width - side) / 2, (photo.height - side) / 2, (photo.width + side) / 2, (photo.height + side) / 2)
        val dst = Rect((center - inner).toInt(), (center - inner).toInt(), (center + inner).toInt(), (center + inner).toInt())
        canvas.drawBitmap(photo, src, dst, Paint(Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
    } else {
        paint.color = color
        canvas.drawCircle(center, center, inner, paint)
        paint.color = Color.WHITE
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = size * INITIAL_TEXT_RATIO
        paint.textAlign = Paint.Align.CENTER
        val baseline = center - (paint.descent() + paint.ascent()) / 2
        canvas.drawText(initialsOf(name).take(1).ifEmpty { "?" }, center, baseline, paint)
    }
    return bitmap
}
