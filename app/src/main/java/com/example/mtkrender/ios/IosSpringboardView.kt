package com.example.mtkrender.ios

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import java.util.Calendar
import kotlin.math.min

/** Полностью самодостаточная отрисовка "рабочего стола" без внешних ресурсов/картинок. */
class IosSpringboardView(context: Context) : View(context) {

    var version: IosVersion = IosVersion.V18
        set(value) { field = value; invalidate() }
    var jailbroken: Boolean = false
        set(value) { field = value; invalidate() }

    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        bg.color = version.background
        canvas.drawRect(0f, 0f, w, h, bg)

        drawStatusBar(canvas, w)
        drawGrid(canvas, w, h)
        drawDock(canvas, w, h)
        drawHomeIndicator(canvas, w, h)

        if (jailbroken && version.supportsJailbreak) {
            badgePaint.color = version.accent
            badgePaint.textSize = 28f
            badgePaint.textAlign = Paint.Align.LEFT
            canvas.drawText("⚙ Jailbroken", 24f, 140f, badgePaint)
        }
    }

    private fun drawStatusBar(canvas: Canvas, w: Float) {
        statusPaint.color = 0xFFFFFFFF.toInt()
        statusPaint.textSize = 30f
        val time = Calendar.getInstance()
        val hh = time.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
        val mm = time.get(Calendar.MINUTE).toString().padStart(2, '0')
        canvas.drawText("$hh:$mm", 40f, 70f, statusPaint)
        // сигнал/вайфай/батарея — простыми фигурами, без иконок Apple
        canvas.drawRect(w - 90f, 48f, w - 50f, 68f, statusPaint)
        canvas.drawRect(w - 140f, 54f, w - 100f, 68f, statusPaint)
        canvas.drawCircle(w - 160f, 58f, 6f, statusPaint)

        when (version.statusBarStyle) {
            StatusBarStyle.DYNAMIC_ISLAND -> {
                val pillW = 180f
                statusPaint.color = 0xFF000000.toInt()
                canvas.drawRoundRect(RectF(w / 2 - pillW / 2, 20f, w / 2 + pillW / 2, 60f), 20f, 20f, statusPaint)
            }
            StatusBarStyle.NOTCH -> {
                val notchW = 260f
                statusPaint.color = 0xFF000000.toInt()
                canvas.drawRoundRect(RectF(w / 2 - notchW / 2, 0f, w / 2 + notchW / 2, 46f), 0f, 0f, statusPaint)
            }
            StatusBarStyle.HOME_BUTTON -> { /* нет верхнего выреза */ }
        }
    }

    private fun drawGrid(canvas: Canvas, w: Float, h: Float) {
        val apps = if (jailbroken && version.supportsJailbreak)
            version.apps + "Cydia-стор" else version.apps
        val cols = 4
        val top = 160f
        val bottom = h - 260f
        val cellW = w / cols
        val rows = (apps.size + cols - 1) / cols
        val cellH = min(220f, (bottom - top) / rows)

        apps.forEachIndexed { i, name ->
            val col = i % cols; val row = i / cols
            val cx = cellW * col + cellW / 2
            val cy = top + cellH * row + cellH / 2 - 20f
            val size = cellW * 0.6f
            iconPaint.color = colorFor(name)
            canvas.drawRoundRect(
                RectF(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2),
                version.cornerRadius, version.cornerRadius, iconPaint
            )
            textPaint.color = 0xFFFFFFFF.toInt()
            textPaint.textSize = size * 0.4f
            canvas.drawText(name.take(1), cx, cy + size * 0.14f, textPaint)
            textPaint.textSize = 24f
            canvas.drawText(name, cx, cy + size / 2 + 32f, textPaint)
        }
    }

    private fun drawDock(canvas: Canvas, w: Float, h: Float) {
        val dockTop = h - 220f
        iconPaint.color = 0x33FFFFFF
        canvas.drawRoundRect(RectF(20f, dockTop, w - 20f, h - 60f), 40f, 40f, iconPaint)
        val n = version.dock.size
        val cellW = (w - 40f) / n
        version.dock.forEachIndexed { i, name ->
            val cx = 20f + cellW * i + cellW / 2
            val cy = dockTop + (h - 60f - dockTop) / 2
            val size = cellW * 0.55f
            iconPaint.color = colorFor(name)
            canvas.drawRoundRect(RectF(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2),
                version.cornerRadius, version.cornerRadius, iconPaint)
            textPaint.color = 0xFFFFFFFF.toInt()
            textPaint.textSize = size * 0.45f
            canvas.drawText(name.take(1), cx, cy + size * 0.16f, textPaint)
        }
    }

    private fun drawHomeIndicator(canvas: Canvas, w: Float, h: Float) {
        when (version.statusBarStyle) {
            StatusBarStyle.HOME_BUTTON -> {
                statusPaint.color = 0x55FFFFFF
                canvas.drawCircle(w / 2, h - 30f, 36f, statusPaint)
            }
            else -> {
                statusPaint.color = 0x99FFFFFF.toInt()
                canvas.drawRoundRect(RectF(w / 2 - 70f, h - 18f, w / 2 + 70f, h - 8f), 6f, 6f, statusPaint)
            }
        }
    }

    private fun colorFor(name: String): Int {
        val base = version.accent
        val variant = (name.hashCode() and 0x3F)
        val r = ((base shr 16 and 0xFF) + variant).coerceAtMost(255)
        val g = (base shr 8 and 0xFF)
        val b = (base and 0xFF)
        return 0xFF000000.toInt() or (r shl 16) or (g shl 8) or b
    }
}
