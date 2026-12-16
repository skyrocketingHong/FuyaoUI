package ing.fuyaoskyrocket.ui.diagnostics

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.view.View

/**
 * FlClash 8cd5c45, AppEnvManager selects DEBUG and BannerLocation.topEnd.
 * Geometry and styling follow Flutter 3.50.2 packages/flutter/lib/src/widgets/banner.dart.
 * Copyright 2014 The Flutter Authors. See assets/fuyaoui/Flutter-LICENSE.
 */
internal class DebugBadge(private val host: View) : Drawable(), View.OnLayoutChangeListener {
    private val scale = host.resources.displayMetrics.density
    private val ribbon = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xa0b71c1c.toInt()
        setShadowLayer(6f * scale, 0f, 0f, 0x7f000000)
    }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
        textSize = 10.2f * scale
        textAlign = Paint.Align.CENTER
    }

    override fun onLayoutChange(view: View, l: Int, t: Int, r: Int, b: Int, ol: Int, ot: Int, or: Int, ob: Int) {
        setBounds(0, 0, r - l, b - t)
    }

    override fun draw(canvas: Canvas) {
        val rtl = host.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val save = canvas.save()
        canvas.translate(if (rtl) 0f else bounds.right.toFloat(), 0f)
        canvas.rotate(if (rtl) -45f else 45f)
        canvas.drawRect(-40f * scale, 28f * scale, 40f * scale, 40f * scale, ribbon)
        canvas.drawText("DEBUG", 0f, 34f * scale - (label.ascent() + label.descent()) / 2f, label)
        canvas.restoreToCount(save)
    }

    override fun setAlpha(alpha: Int) { label.alpha = alpha; ribbon.alpha = 160 * alpha / 255 }
    override fun setColorFilter(filter: ColorFilter?) { label.colorFilter = filter; ribbon.colorFilter = filter }
    @Deprecated("Deprecated in Android")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
