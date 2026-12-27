package ing.fuyaoskyrocket.ui.component.delete

import android.graphics.*
import androidx.compose.ui.geometry.Offset
import kotlin.math.*

/** Arc length is measured on the original sheet. Order the mesh passes by depth,
 * keeping the source alpha mask on both faces. */
internal class Curl(private val image: Bitmap, hit: Offset, private val k: Float, tint: Int, dark: Boolean) {
    private val w = image.width.toFloat()
    private val h = image.height.toFloat()
    private val x0 = if (hit.x < w/2) 0f else w
    private val y0 = if (hit.y < h/2) 0f else h
    private val dx = if (x0 == 0f) .48192f else -.48192f
    private val dy = if (y0 == 0f) .87622f else -.87622f
    private val reach = abs(dx)*w + abs(dy)*h
    private val cols = ceil(w/5).toInt()
    private val rows = ceil(h/5).toInt()
    private val count = (cols+1)*(rows+1)
    private val mesh = FloatArray(count*2)
    private val shadow = FloatArray(count*2)
    private val stuck = IntArray(count)
    private val front = IntArray(count)
    private val back = IntArray(count)
    private val rimMask = IntArray(count)
    private val shade = IntArray(count)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val white = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)
    private val black = PorterDuffColorFilter(Color.BLACK, PorterDuff.Mode.SRC_IN)
    private val adhesive = if (dark) 31 else 87
    private val opacity = if (dark) 128 else 87
    private val ink = FloatArray(3).let {
        Color.colorToHSV(tint,it)
        it[1] = min(1f,it[1]*1.5f)*.88f
        it[2] = min(1f,it[2]*1.06f+.12f)
        Color.HSVToColor(it)
    }
    private val paperColor = PorterDuffColorFilter(ink, PorterDuff.Mode.SRC_IN)
    private var shift = 0f
    private var z = 0f
    private var angle = 0f

    private fun bend(distance: Float, p: Float) {
        val e = max(0f,reach*p*p*(1.6f-.6f*p)-distance)
        val radius = 20*k
        val wide = 420*k
        val a = min(1.3f+.5f*p,e/radius)
        angle = a + max(0f,e-radius*a)/wide
        shift = e-radius*sin(a)-wide*(sin(angle)-sin(a))
        z = radius*(1-cos(a))+wide*(cos(a)-cos(angle))
    }

    private fun lit(color: Int, light: Float): Int {
        fun channel(c: Int) = (c*light).toInt().coerceIn(0,255)
        return Color.rgb(channel(Color.red(color)),channel(Color.green(color)),channel(Color.blue(color)))
    }

    fun draw(c: Canvas, t: Float, cx: Float, cy: Float) {
        val p = min(1f,t/.62f)
        val free = max(0f,t-.62f)
        val drag = (1-exp(-5*free))/5
        val alpha = ((.55f-free)/.25f).coerceIn(0f,1f)
        if (alpha == 0f) return
        if (free < .3f) {
            paint.colorFilter = white
            paint.alpha = (adhesive*(1-free/.3f)).toInt()
            c.drawBitmap(image,0f,0f,paint)
        }
        var velocity = 0f
        var vz = 0f
        var center = 0f
        if (free > 0) {
            // Estimate the sheet velocity immediately before the last point detaches.
            for (j in 0..8) for (i in 0..8) {
                val d = (w*i/8-x0)*dx+(h*j/8-y0)*dy
                bend(d, 1-.006f/.62f)
                val a = shift
                val b = z
                bend(d, 1f)
                center += shift/81
                velocity += (shift-a)/(.006f*81)
                vz += (z-b)/(.006f*81)
            }
        }
        val drop = 300*k*(free-drag)
        val travel = velocity*drag
        var index = 0
        for (j in 0..rows) for (i in 0..cols) {
            val x = i*w/cols
            val y = j*h/rows
            val distance = (x-x0)*dx+(y-y0)*dy
            bend(distance,p)
            val depth = z+vz*drag
            val perspective = 1400/max(350f,1400-depth)
            val px = x+dx*(shift+travel)
            val py = y+dy*(shift+travel)+drop
            mesh[index*2] = cx+(px-cx)*perspective
            mesh[index*2+1] = cy+(py-cy)*perspective
            shadow[index*2] = px+.14f*depth
            shadow[index*2+1] = py+.22f*depth
            val facing = cos(angle)
            val side = sign(facing)
            val light = (-(.35f*dx+.55f*dy)*sin(angle)+.76f*facing)*side
            val rim = (1-abs(facing)).pow(5)*.5f
            val spec = max(0f,(light+abs(facing))/1.876f).pow(24)*.14f*min(1f,angle*2)
            val brightness = .74f+.26f*max(0f,light)/.76f+spec+rim
            val crease = (distance-reach*p*p*(1.6f-.6f*p))/(16*k)
            stuck[index] = if (angle == 0f) lit(Color.WHITE,.84f+.16f*min(1f,crease)) else 0
            shade[index] = Color.argb((opacity*min(1f,depth/14)/(1+depth/170)).toInt(),0,0,0)
            front[index] = if (angle > 0 && facing >= 0) lit(Color.WHITE,brightness) else 0
            val edge = min(min(x,w-x),min(y,h-y)) < 6*k
            back[index] = if (facing < 0) Color.WHITE else 0
            rimMask[index] = if (facing >= 0) 0 else if (edge) Color.WHITE
                else Color.argb((255*(spec+rim).coerceIn(0f,1f)).toInt(),255,255,255)
            index++
        }
        paint.alpha = (255*alpha).toInt()
        paint.colorFilter = null
        c.drawBitmapMesh(image,cols,rows,mesh,0,stuck,0,paint)
        c.rotate(137.51f*drag*sign(dx),w/2+dx*(center+travel),h/2+dy*(center+travel)+drop)
        paint.colorFilter = black
        paint.maskFilter = BlurMaskFilter(8*k+min(45f,free*120),BlurMaskFilter.Blur.NORMAL)
        c.drawBitmapMesh(image,cols,rows,shadow,0,shade,0,paint)
        paint.maskFilter = null
        paint.colorFilter = null
        c.drawBitmapMesh(image,cols,rows,mesh,0,front,0,paint)
        paint.colorFilter = paperColor
        c.drawBitmapMesh(image,cols,rows,mesh,0,back,0,paint)
        paint.colorFilter = white
        c.drawBitmapMesh(image,cols,rows,mesh,0,rimMask,0,paint)
    }
}
