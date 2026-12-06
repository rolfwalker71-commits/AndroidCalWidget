package ch.rolfwalker.calwidget.render

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils

/**
 * Drawing context for one widget bitmap. All values are dp: the canvas is already scaled by the screen density,
 * so the layouts read like the mockups (2 × 2 = 160 dp, 4 × 2 = 328 × 160 dp, 4 × 4 = 328 × 328 dp).
 */
class Dc(val canvas: Canvas, val pal: Pal, val w: Float, val h: Float) {
    private val tp = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val rect = RectF()
    private val faces = HashMap<Int, Typeface>()

    private fun face(weight: Int) = faces.getOrPut(weight) { Typeface.create(Typeface.DEFAULT, weight, false) }

    /** The rounded widget card. [color] defaults to the palette background (with the chosen opacity). */
    fun card(color: Int = pal.bg) {
        fill.shader = null
        fill.color = color
        rect.set(0f, 0f, w, h)
        canvas.drawRoundRect(rect, RADIUS, RADIUS, fill)
    }

    fun cardGradient(from: Int, to: Int) {
        fill.shader = LinearGradient(0f, 0f, w * 0.34f, h * 0.94f, from, to, Shader.TileMode.CLAMP)
        fill.color = 0xFF000000.toInt()
        rect.set(0f, 0f, w, h)
        canvas.drawRoundRect(rect, RADIUS, RADIUS, fill)
        fill.shader = null
    }

    fun rr(l: Float, t: Float, r: Float, b: Float, rad: Float, color: Int) {
        fill.shader = null
        fill.color = color
        rect.set(l, t, r, b)
        canvas.drawRoundRect(rect, rad, rad, fill)
    }

    fun circle(cx: Float, cy: Float, r: Float, color: Int) {
        fill.shader = null
        fill.color = color
        canvas.drawCircle(cx, cy, r, fill)
    }

    fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Int, width: Float = 1f) {
        stroke.color = color
        stroke.strokeWidth = width
        canvas.drawLine(x1, y1, x2, y2, stroke)
    }

    fun arc(cx: Float, cy: Float, r: Float, color: Int, width: Float) {
        stroke.color = color
        stroke.strokeWidth = width
        canvas.drawCircle(cx, cy, r, stroke)
    }

    /** Coloured event bar, 3 dp wide. */
    fun bar(x: Float, top: Float, height: Float, color: Int) = rr(x, top, x + 3f, top + height, 1.5f, color)

    private fun prep(size: Float, weight: Int, color: Int, ls: Float) {
        tp.typeface = face(weight)
        tp.textSize = scaled(size)
        tp.letterSpacing = ls
        tp.color = color
        tp.fontFeatureSettings = "tnum"
    }

    fun textW(s: String, size: Float, weight: Int = 400, ls: Float = 0f): Float {
        prep(size, weight, 0, ls)
        return tp.measureText(s)
    }

    /**
     * One line of text, vertically centred in a line box of height [lh] that starts at [top].
     * Text wider than [maxW] is cut with an ellipsis. Returns the drawn width.
     */
    fun text(
        s: String, x: Float, top: Float, size: Float, color: Int, weight: Int = 400, lh: Float = size * 1.25f,
        align: Paint.Align = Paint.Align.LEFT, maxW: Float = Float.MAX_VALUE, ls: Float = 0f,
    ): Float {
        if (s.isEmpty()) return 0f
        prep(size, weight, color, ls)
        val shown: CharSequence = if (maxW < Float.MAX_VALUE && tp.measureText(s) > maxW) TextUtils.ellipsize(s, tp, maxW, TextUtils.TruncateAt.END) else s
        val width = tp.measureText(shown, 0, shown.length)
        val fm = tp.fontMetrics
        val baseline = top + (lh - (fm.descent - fm.ascent)) / 2f - fm.ascent
        val left = when (align) {
            Paint.Align.LEFT -> x
            Paint.Align.CENTER -> x - width / 2f
            Paint.Align.RIGHT -> x - width
        }
        tp.textAlign = Paint.Align.LEFT
        canvas.drawText(shown, 0, shown.length, left, baseline, tp)
        return width
    }

    /** Wrapped text with at most [maxLines] lines. Returns the height used. */
    fun block(s: String, x: Float, top: Float, width: Float, size: Float, weight: Int, color: Int, maxLines: Int): Float {
        prep(size, weight, color, 0f)
        val layout = StaticLayout.Builder.obtain(s, 0, s.length, tp, width.toInt().coerceAtLeast(1))
            .setMaxLines(maxLines).setEllipsize(TextUtils.TruncateAt.END).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
        canvas.save()
        canvas.translate(x, top)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    companion object {
        const val RADIUS = 28f

        /** All small and medium text is drawn larger than the mockups; the big numbers already are. */
        const val TEXT_SCALE = 1.2f
        fun scaled(size: Float) = if (size >= 30f) size else size * TEXT_SCALE
    }
}
