package ing.fuyaoskyrocket.ui.component.delete

import android.graphics.*
import android.os.Build
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asComposeRenderEffect
import kotlin.math.*
import kotlin.random.Random

internal fun gapProgress(t: Float, delay: Int): Float {
    val p = ((t - delay / 1000f) / .52f).coerceIn(0f, 1f)
    return if (p == 1f) 1f else 1 - exp(-7 * p) * cos(6 * p)
}

internal data class Reaction(val y: Float = 0f, val turn: Float = 0f, val scale: Float = 1f, val warp: Float = 0f)

internal class ExitImage(val width: Int, val height: Int, val hit: Offset, val motion: DeleteMotion,
    val dark: Boolean, val accent: Int, category: Int, brand: Int) {
    val k = sqrt(width.toFloat() * height / 56160f).coerceIn(.6f, 1.4f)
    var exit = motion.exit
        private set
    private val tint = when (motion.ink) {
        Ink.Theme -> accent
        Ink.Mixed -> category
        Ink.Fixed -> brand
    }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var bitmap: Bitmap? = null
    private var blocks: Blocks? = null
    private var curl: Curl? = null
    private var fire: Fire? = null

    fun fallback() { exit = Exit.Fade }

    fun preparePreview(image: Bitmap) { bitmap = image }

    fun attach(image: Bitmap) {
        bitmap = image
        when (exit) {
            Exit.Blocks -> blocks = Blocks(image, hit, k)
            Exit.Peel -> curl = Curl(image, hit, k, tint, dark)
            Exit.Burn, Exit.Plume -> if (Build.VERSION.SDK_INT >= 33)
                fire = Fire(image, hit, k, exit == Exit.Plume, motion.ink == Ink.Theme, accent, dark)
            else fallback()
            else -> Unit
        }
    }

    fun draw(canvas: Canvas, t: Float, cx: Float, cy: Float, floor: Float) {
        val image = bitmap
        if (image == null) {
            if (exit != Exit.Fade) return
            paint.color = accent
            paint.alpha = (32 * (1 - t / .22f).coerceIn(0f, 1f)).toInt()
            canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), 12*k, 12*k, paint)
            return
        }
        if (t == 0f) { canvas.drawBitmap(image, 0f, 0f, null); return }
        try {
            when (exit) {
                Exit.Blocks -> blocks?.draw(canvas, t, floor)
                Exit.Peel -> curl?.draw(canvas, t, cx, cy)
                Exit.Burn, Exit.Plume -> if (Build.VERSION.SDK_INT >= 33) fire?.draw(canvas, t)
                Exit.Fade -> {
                    val p = (t / .22f).coerceIn(0f, 1f)
                    canvas.scale(1 - .04f*p, 1 - .04f*p, width / 2f, height / 2f)
                    paint.alpha = (255 * (1 - p)).toInt()
                    canvas.drawBitmap(image, 0f, 0f, paint)
                }
                Exit.Off -> Unit
            }
        } catch (_: RuntimeException) { fallback() }
        catch (_: OutOfMemoryError) { fallback() }
    }

    private fun intensity(t: Float) = (t / .15f).coerceIn(0f, 1f) *
        (((if (exit == Exit.Burn) 1.4f else 1.25f) - t) / .35f).coerceIn(0f, 1f)

    fun reaction(t: Float, distance: Float): Reaction {
        if (distance == 0f) return Reaction()
        val d = sign(distance) / max(1f, abs(distance))
        val link = if (motion.neighbors) d else 0f
        return when (exit) {
            Exit.Burn, Exit.Plume -> {
                val plume = exit == Exit.Plume
                val p = intensity(t)
                val heat = if (motion.heat) p * abs(d) * (if (d > 0) .6f else 1f) * (if (plume) 5 else 4) else 0f
                Reaction(link * p * k * (if (plume) 7 else 3), scale = 1 - .006f*p*abs(link), warp = heat)
            }
            Exit.Blocks -> {
                val s = t - .07f
                if (s < 0) Reaction() else Reaction(18*k*link*exp(-6.5f*s)*sin(24*s),
                    1.1f*link*exp(-6.5f*s)*sin(20*s), 1 - .018f*abs(link)*exp(-9*s))
            }
            Exit.Peel -> {
                val s = t - .62f
                Reaction(-6*k*link*(if (s <= 0) t / .62f else exp(-7*s)*cos(26*s)))
            }
            else -> Reaction()
        }
    }

    fun light(canvas: Canvas, t: Float, d: Float, w: Float, h: Float) {
        if (!motion.neighbors || !exit.fire || intensity(t) == 0f || abs(d) > 3) return
        val x = if (exit == Exit.Plume) w / 2 else hit.x + ((if (hit.x > w / 2) 0f else w) - hit.x) * min(1f,t/1.15f)
        val alpha = intensity(t) * (if (dark) .5f else 1f) * (.8f + .2f*sin(31*t)*sin(13*t)) * .42f / max(1f,d*d)
        val color = if (motion.ink == Ink.Theme) accent else if (exit == Exit.Burn) 0xffffb060.toInt() else 0xffffb296.toInt()
        paint.shader = RadialGradient(x, if (d > 0) 0f else h, 166*k, color, Color.TRANSPARENT, Shader.TileMode.CLAMP)
        paint.alpha = (255 * alpha).toInt()
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
        paint.xfermode = null
    }
}

internal class HeatWarp {
    private var shader: RuntimeShader? = null
    private var failed = false
    fun effect(t: Float, strength: Float): androidx.compose.ui.graphics.RenderEffect? {
        if (strength <= .01f || failed || Build.VERSION.SDK_INT < 33) return null
        return try {
            val program = shader ?: RuntimeShader("""
                uniform shader row;
                uniform float time, amount;
                half4 main(float2 p) {
                    float v = (p.y + 170.0*time)*0.07854;
                    return row.eval(p + amount*float2(sin(v + sin(p.x*.016)), cos(v)*.33));
                }
            """).also { shader = it }
            program.setFloatUniform("time", t)
            program.setFloatUniform("amount", strength)
            RenderEffect.createRuntimeShaderEffect(program, "row").asComposeRenderEffect()
        } catch (_: RuntimeException) { failed = true; null }
    }
}

private class Blocks(val image: Bitmap, hit: Offset, val k: Float) {
    private data class Piece(val rect: Rect, val vx: Float, val vy: Float, val spin: Float,
        val delay: Float, val land: Float, val fade: Float, val shade: Float)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val pieces = buildList {
        val rand = Random(image.generationId)
        fun noise() = rand.nextFloat()
        val w = image.width
        val h = image.height
        val grid = if (w < 200 || h < 60) 18 else 36
        for (y in 0 until h step grid) for (x in 0 until w step grid) {
            val chunk = min(grid, when (noise()) { in 0f..0.35f -> 36; in .35f..0.8f -> 18; else -> 9 })
            for (j in y until min(y + grid, h) step chunk) for (i in x until min(x + grid, w) step chunk) {
                val rect = Rect(i, j, min(i + chunk,w), min(j + chunk,h))
                val dx = rect.exactCenterX() - hit.x + 40*noise() - 20
                val dy = (rect.exactCenterY() - hit.y - 14*k)*2.2f + 40*noise() - 20
                val len = max(1f, hypot(dx,dy))
                val speed = (200 + 400*noise() + 220*max(0f,1-len/w))*(1.25f-chunk/72f)*k
                add(Piece(rect, dx*speed/len, dy*speed/len - 430*k, 688*noise()-344,
                    .03f*noise(), 26*k*noise(), .95f+.3f*noise(), .08f*noise()))
            }
        }
    }

    fun draw(c: Canvas, t: Float, bottom: Float) {
        if (t < .07f) {
            val hit = sin(Math.PI.toFloat()*t/.07f)
            c.scale(1+.04f*hit, 1+.04f*hit, image.width/2f, image.height/2f)
            paint.colorFilter = LightingColorFilter(Color.WHITE, Color.rgb((140*hit).toInt(),(140*hit).toInt(),(140*hit).toInt()))
            c.drawBitmap(image,0f,0f,paint)
            paint.colorFilter = null
            return
        }
        val g = 2300*k
        for (piece in pieces) {
            val r = piece.rect
            val age = max(0f,t-.07f-piece.delay)
            val fade = ((t-piece.fade)/.25f).coerceIn(0f,1f)
            if (fade >= 1) continue
            val floor = max(0f, bottom-r.bottom-piece.land)
            val speed = sqrt(piece.vy*piece.vy+2*g*floor)
            val land = (speed-piece.vy)/g
            val after = max(0f,age-land)
            val y = if (age < land) piece.vy*age+.5f*g*age*age else floor+min(0f,after*(.5f*g*after-.42f*speed))
            val save = c.save()
            c.translate(piece.vx*(age-.4f*after),y)
            c.rotate(piece.spin*(age-.6f*after),r.exactCenterX(),r.exactCenterY())
            c.scale(1-.8f*fade,1-.8f*fade,r.exactCenterX(),r.exactCenterY())
            paint.color = Color.WHITE
            paint.alpha = (255*(1-fade)).toInt()
            c.drawBitmap(image,r,r,paint)
            paint.color = Color.BLACK
            paint.alpha = (255*piece.shade*(1-fade)).toInt()
            c.drawRect(r,paint)
            paint.alpha = (85*(1-fade)).toInt()
            c.drawRect(r.left.toFloat(),max(r.top,r.bottom-3).toFloat(),r.right.toFloat(),r.bottom.toFloat(),paint)
            c.drawRect(max(r.left,r.right-3).toFloat(),r.top.toFloat(),r.right.toFloat(),r.bottom.toFloat(),paint)
            paint.style = Paint.Style.STROKE
            paint.alpha = (51*(1-fade)).toInt()
            c.drawRect(r,paint)
            paint.style = Paint.Style.FILL
            c.restoreToCount(save)
        }
    }
}
