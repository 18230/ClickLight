package com.gaoqi.clicklight

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator

/**
 * A physical rocker wall switch. Press the top half to turn on, the bottom half to turn off.
 * The pressed half sinks into the well, the other half rises and shows its edge.
 */
class SwitchView(context: Context) : View(context) {

    var isOn = false
        private set
    var onToggle: ((Boolean) -> Unit)? = null

    private var tilt = -1f            // -1 = off (bottom pressed), 1 = on (top pressed)
    private var nudge = 0f            // small extra press while finger is down
    private val d = resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val well = RectF(); private val rocker = RectF()

    init { setLayerType(LAYER_TYPE_SOFTWARE, null) }

    fun setOn(on: Boolean, animate: Boolean) {
        if (on == isOn) return
        isOn = on
        val target = if (on) 1f else -1f
        if (!animate) { tilt = target; invalidate(); return }
        ValueAnimator.ofFloat(tilt, target).apply {
            duration = 70                       // a snap, not a slide
            interpolator = DecelerateInterpolator(2f)
            addUpdateListener { tilt = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.action) {
            MotionEvent.ACTION_DOWN -> {
                val wantOn = e.y < height / 2f
                if (wantOn != isOn) { setOn(wantOn, true); onToggle?.invoke(isOn) }
                nudge = 1f; invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                // sliding a finger up/down across the rocker also flips it
                val wantOn = e.y < height / 2f - 30 * d
                val wantOff = e.y > height / 2f + 30 * d
                if (wantOn && !isOn) { setOn(true, true); onToggle?.invoke(true) }
                if (wantOff && isOn) { setOn(false, true); onToggle?.invoke(false) }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { nudge = 0f; invalidate(); performClick() }
        }
        return true
    }

    override fun performClick(): Boolean { super.performClick(); return true }

    var theme: Theme = Theme.get(0)
        set(v) { field = v; invalidate() }

    override fun onDraw(c: Canvas) {
        val th = theme
        val w = width.toFloat(); val h = height.toFloat()
        val ww = minOf(w * 0.56f, h * 0.36f); val wh = ww * 1.55f
        val cx = w / 2; val cy = h / 2
        val on01 = ((tilt + 1) / 2).coerceIn(0f, 1f)
        p.reset(); p.isAntiAlias = true

        c.drawColor(lerp(th.bg, th.bgOn, on01))
        if (on01 > 0.01f) {
            p.shader = RadialGradient(cx, cy, ww * 1.6f,
                Color.argb(((if (th.dark) 70 else 55) * on01).toInt(), 255, 190, 100), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, ww * 1.6f, p); p.shader = null
        }

        // recess: a soft-edged well directly in the surface (no wall plate)
        well.set(cx - ww / 2, cy - wh / 2, cx + ww / 2, cy + wh / 2)
        val wr = 22 * d
        // outer highlight / lower rim so the well reads as cut into the surface
        p.color = if (th.dark) Color.argb(30, 255, 255, 255) else Color.argb(110, 255, 255, 255)
        c.drawRoundRect(RectF(well.left, well.top + 2 * d, well.right, well.bottom + 2 * d), wr, wr, p)
        p.color = th.well
        c.drawRoundRect(well, wr, wr, p)
        p.shader = LinearGradient(0f, well.top, 0f, well.top + 18 * d,
            Color.argb(if (th.dark) 90 else 40, 0, 0, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawRoundRect(well, wr, wr, p); p.shader = null

        val inset = 6 * d
        rocker.set(well.left + inset, well.top + inset, well.right - inset, well.bottom - inset)
        val t = (tilt + (if (isOn) 0.12f else -0.12f) * nudge).coerceIn(-1.15f, 1.15f)
        val mid = rocker.centerY()
        val lip = 14 * d * kotlin.math.abs(t)
        val r = 17 * d

        // soft drop shadow under the whole rocker
        p.setShadowLayer(14 * d, 0f, 6 * d, Color.argb(if (th.dark) 120 else 55, 0, 0, 0))
        p.color = th.shade
        c.drawRoundRect(rocker, r, r, p); p.clearShadowLayer()
        // shadow the raised half casts
        p.color = Color.argb((40 * kotlin.math.abs(t)).toInt(), 0, 0, 0)
        if (t > 0) c.drawRoundRect(RectF(rocker.left, mid, rocker.right, rocker.bottom + 3 * d), r, r, p)
        else c.drawRoundRect(RectF(rocker.left, rocker.top - 3 * d, rocker.right, mid), r, r, p)

        drawHalf(c, rocker.left, rocker.top, rocker.right, mid, top = true, raised = -t, lip = if (t < 0) lip else 0f, r = r)
        drawHalf(c, rocker.left, mid, rocker.right, rocker.bottom, top = false, raised = t, lip = if (t > 0) lip else 0f, r = r)

        p.shader = null; p.color = Color.argb(if (th.dark) 60 else 30, 0, 0, 0); p.strokeWidth = 1.2f * d
        c.drawLine(rocker.left + 4 * d, mid, rocker.right - 4 * d, mid, p)

        val markY = rocker.top + (mid - rocker.top) * 0.45f + (if (t < 0) lip * 0.3f else 0f)
        p.color = if (isOn) th.markOn else th.mark
        if (isOn) p.setShadowLayer(8 * d, 0f, 0f, th.markOn)
        c.drawRoundRect(RectF(cx - 11 * d, markY - 2.2f * d, cx + 11 * d, markY + 2.2f * d), 2.2f * d, 2.2f * d, p)
        p.clearShadowLayer()
        p.style = Paint.Style.STROKE; p.strokeWidth = 2.2f * d; p.color = th.mark
        c.drawCircle(cx, mid + (rocker.bottom - mid) * 0.55f, 6.5f * d, p)
        p.style = Paint.Style.FILL
    }

    private fun drawHalf(c: Canvas, l: Float, t: Float, rgt: Float, b: Float, top: Boolean, raised: Float, lip: Float, r: Float) {
        val th = theme
        val face = RectF(l, t, rgt, b)
        p.color = Color.WHITE
        val outer = if (raised > 0) th.light else lerp(th.shade, th.deep, -raised)
        val inner = if (raised > 0) lerp(th.light, th.shade, 0.45f) else lerp(th.shade, th.deep, 0.5f)
        p.shader = if (top) LinearGradient(0f, t, 0f, b, outer, inner, Shader.TileMode.CLAMP)
                   else LinearGradient(0f, t, 0f, b, inner, outer, Shader.TileMode.CLAMP)
        val radii = if (top) floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f) else floatArrayOf(0f, 0f, 0f, 0f, r, r, r, r)
        c.drawPath(Path().apply { addRoundRect(face, radii, Path.Direction.CW) }, p); p.shader = null
        if (lip > 0.5f) {
            val lr = if (top) RectF(l, t, rgt, t + lip) else RectF(l, b - lip, rgt, b)
            p.shader = LinearGradient(0f, lr.top, 0f, lr.bottom,
                if (top) th.lipTop else lerp(th.light, th.lipBot, 0.4f),
                if (top) lerp(th.lipTop, th.shade, 0.5f) else th.lipBot, Shader.TileMode.CLAMP)
            c.drawPath(Path().apply { addRoundRect(lr, radii, Path.Direction.CW) }, p); p.shader = null
        }
    }

    private fun lerp(a: Int, b: Int, k0: Float): Int {
        val k = k0.coerceIn(0f, 1f)
        return Color.rgb((Color.red(a) + (Color.red(b) - Color.red(a)) * k).toInt(),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * k).toInt(),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * k).toInt())
    }
}
