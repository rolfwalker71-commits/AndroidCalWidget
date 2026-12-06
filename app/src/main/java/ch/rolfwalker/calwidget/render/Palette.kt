package ch.rolfwalker.calwidget.render

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import ch.rolfwalker.calwidget.data.DesignMode
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/** OKLCH colour helpers (same colour model as the mockups). */
object Ok {
    private fun gamma(v: Double) = if (v <= 0.0031308) 12.92 * v else 1.055 * v.pow(1 / 2.4) - 0.055
    private fun lin(v: Double) = if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)

    private fun rgb(l: Double, c: Double, h: Double): DoubleArray {
        val hr = Math.toRadians(h)
        val a = c * cos(hr)
        val b = c * sin(hr)
        val l_ = l + 0.3963377774 * a + 0.2158037573 * b
        val m_ = l - 0.1055613458 * a - 0.0638541728 * b
        val s_ = l - 0.0894841775 * a - 1.2914855480 * b
        val ll = l_ * l_ * l_
        val mm = m_ * m_ * m_
        val ss = s_ * s_ * s_
        return doubleArrayOf(
            4.0767416621 * ll - 3.3077115913 * mm + 0.2309699292 * ss,
            -1.2684380046 * ll + 2.6097574011 * mm - 0.3413193965 * ss,
            -0.0041960863 * ll - 0.7034186147 * mm + 1.7076147010 * ss,
        )
    }

    /** Colour from OKLCH; chroma is reduced until it fits into sRGB. */
    fun argb(l: Double, c: Double, h: Double, alpha: Int = 255): Int {
        var cc = c
        var v = rgb(l, cc, h)
        var guard = 0
        while (guard++ < 40 && v.any { it < -0.0005 || it > 1.0005 }) {
            cc *= 0.92
            v = rgb(l, cc, h)
        }
        fun ch(x: Double) = (gamma(x.coerceIn(0.0, 1.0)) * 255).toInt().coerceIn(0, 255)
        return Color.argb(alpha, ch(v[0]), ch(v[1]), ch(v[2]))
    }

    /** Returns lightness, chroma, hue (degrees) of an sRGB colour. */
    fun lch(argb: Int): Triple<Double, Double, Double> {
        val r = lin(Color.red(argb) / 255.0)
        val g = lin(Color.green(argb) / 255.0)
        val b = lin(Color.blue(argb) / 255.0)
        val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
        val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
        val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
        val ll = 0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s
        val a = 1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s
        val bb = 0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s
        var h = Math.toDegrees(atan2(bb, a))
        if (h < 0) h += 360.0
        return Triple(ll, hypot(a, bb), h)
    }
}

fun withAlpha(color: Int, alpha: Int) = Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

/** All colours of one widget, derived from the design mode, the accent hue and the opacity. */
class Pal(val dark: Boolean, val hue: Double, opacityPercent: Int) {
    val alpha = (opacityPercent.coerceIn(0, 100) * 255 / 100)
    val bgSolid = if (dark) Ok.argb(0.26, 0.02, hue) else Ok.argb(0.978, 0.01, hue)
    val bg = withAlpha(bgSolid, alpha)
    val fg = if (dark) Ok.argb(0.94, 0.008, hue) else Ok.argb(0.22, 0.02, hue)
    val mute = if (dark) Ok.argb(0.76, 0.02, hue) else Ok.argb(0.48, 0.02, hue)
    val acc = if (dark) Ok.argb(0.8, 0.12, hue) else Ok.argb(0.5, 0.18, hue)
    val onAcc = if (dark) Ok.argb(0.22, 0.05, hue) else Color.WHITE
    val accC = if (dark) Ok.argb(0.4, 0.08, hue) else Ok.argb(0.9, 0.05, hue)
    val line = if (dark) Ok.argb(0.38, 0.02, hue) else Ok.argb(0.88, 0.015, hue)
    val surf = if (dark) Ok.argb(0.31, 0.02, hue) else Ok.argb(0.94, 0.02, hue)
    val red = if (dark) Color.parseColor("#FF8A80") else Color.parseColor("#D3302A")

    /** Calendar colours are kept readable: darker in the light design, lighter in the dark one. */
    fun cal(argb: Int): Int {
        val (l, c, h) = Ok.lch(argb)
        return if (dark) Ok.argb(l.coerceAtLeast(0.76), c.coerceAtMost(0.16), h) else Ok.argb(l.coerceAtMost(0.56), c.coerceAtLeast(0.09), h)
    }

    companion object {
        fun isNight(ctx: Context) =
            (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        /** Hue of the wallpaper accent (Android 12+), otherwise [fallback]. */
        fun systemHue(ctx: Context, fallback: Double): Double {
            if (Build.VERSION.SDK_INT < 31) return fallback
            return runCatching { Ok.lch(ctx.getColor(android.R.color.system_accent1_500)).third }.getOrDefault(fallback)
        }

        fun of(ctx: Context, mode: DesignMode, hue: Int, opacity: Int): Pal {
            val dark = when (mode) {
                DesignMode.Light -> false
                DesignMode.Dark -> true
                else -> isNight(ctx)
            }
            val h = if (mode == DesignMode.Dynamic) systemHue(ctx, hue.toDouble()) else hue.toDouble()
            return Pal(dark, if (abs(h) < 1e-6) 1.0 else h, opacity)
        }
    }
}
