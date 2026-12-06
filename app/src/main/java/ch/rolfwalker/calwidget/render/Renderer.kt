package ch.rolfwalker.calwidget.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import ch.rolfwalker.calwidget.data.DesignMode
import ch.rolfwalker.calwidget.data.Resolved

object Renderer {
    /**
     * Draws one widget into a bitmap of [wDp] × [hDp]. The bitmap is limited so that Android accepts it as widget image.
     */
    fun render(ctx: Context, v: Variant, wDp: Float, hDp: Float, s: Snap, pal: Pal): Bitmap {
        val dm = ctx.resources.displayMetrics
        var density = dm.density
        val screen = dm.widthPixels.toLong() * dm.heightPixels
        val maxPixels = (screen * 1.0).toLong()
        val px = (wDp * density).toLong() * (hDp * density).toLong()
        if (px > maxPixels) density *= Math.sqrt(maxPixels.toDouble() / px).toFloat()
        val bmp = Bitmap.createBitmap((wDp * density).toInt().coerceAtLeast(1), (hDp * density).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.scale(density, density)
        val d = Dc(canvas, pal, wDp, hDp)
        if (!s.access) {
            noAccess(d)
            return bmp
        }
        when (v.id) {
            "22a" -> draw22a(d, s)
            "22b" -> draw22b(d, s)
            "22c" -> draw22c(d, s)
            "22d" -> draw22d(d, s)
            "22e" -> draw22e(d, s)
            "22f" -> draw22f(d, s)
            "42a" -> draw42a(d, s)
            "42b" -> draw42b(d, s)
            "42c" -> draw42c(d, s)
            "42d" -> draw42d(d, s)
            "44a" -> draw44a(d, s)
            "44b" -> draw44b(d, s)
            "44c" -> draw44c(d, s)
            "44d" -> draw44d(d, s)
        }
        return bmp
    }

    fun pal(ctx: Context, cfg: Resolved) = Pal.of(ctx, cfg.mode, cfg.hue, cfg.opacity)

    /** Shown while the app may not read the calendars. */
    private fun noAccess(d: Dc) {
        val p = d.pal
        d.card()
        val cx = d.w / 2f
        val cy = d.h / 2f
        d.circle(cx, cy - 22f, 16f, p.accC)
        d.line(cx - 6f, cy - 22f, cx + 6f, cy - 22f, p.acc, 2f)
        d.line(cx, cy - 28f, cx, cy - 16f, p.acc, 2f)
        d.text("Kalenderzugriff erlauben", cx, cy + 2f, 13f, p.fg, 500, lh = 18f, align = Paint.Align.CENTER, maxW = d.w - 24f)
        d.text("Tippen zum Öffnen", cx, cy + 20f, 11.5f, p.mute, 400, lh = 16f, align = Paint.Align.CENTER, maxW = d.w - 24f)
    }

    /** Ignore: design mode override helper for previews. */
    fun previewCfg(base: Resolved, mode: DesignMode?) = if (mode == null) base else base.copy(mode = mode)
}
