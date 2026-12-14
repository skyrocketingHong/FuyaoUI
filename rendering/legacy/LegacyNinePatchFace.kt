package ing.fuyaoskyrocket.ui.legacy

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.NinePatchDrawable
import androidx.compose.ui.unit.IntRect

internal data class FaceInsets(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    companion object { val None = FaceInsets(0, 0, 0, 0) }
}

/** Sample the small native asset once. Only its uniform center may be overpainted. */
internal fun readNinePatchFaceInsets(frame: Drawable, densityDpi: Int): FaceInsets {
    if (frame !is NinePatchDrawable) return FaceInsets.None
    val width = frame.intrinsicWidth
    val height = frame.intrinsicHeight
    val padding = Rect().also { frame.getPadding(it) }
    val face = IntRect(padding.left, padding.top, width - padding.right, height - padding.bottom)
    if (face.isEmpty) return FaceInsets.None

    val previousBounds = frame.copyBounds()
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    return try {
        bitmap.density = densityDpi
        frame.setBounds(0, 0, width, height)
        frame.draw(Canvas(bitmap))
        uniformFaceInsets(face, bitmap::getPixel)
    } finally {
        frame.bounds = previousBounds
        bitmap.recycle()
    }
}

internal fun uniformFaceInsets(face: IntRect, pixel: (Int, Int) -> Int): FaceInsets {
    val center = face.center
    val color = pixel(center.x, center.y)
    var left = center.x
    var right = center.x + 1
    while (left > face.left && pixel(left - 1, center.y) == color) left--
    while (right < face.right && pixel(right, center.y) == color) right++

    fun uniformRow(y: Int) = (left until right).all { x -> pixel(x, y) == color }
    var top = center.y
    var bottom = center.y + 1
    while (top > face.top && uniformRow(top - 1)) top--
    while (bottom < face.bottom && uniformRow(bottom)) bottom++
    return FaceInsets(left - face.left, top - face.top, face.right - right, face.bottom - bottom)
}
