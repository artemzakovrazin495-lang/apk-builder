package com.example.fluffy

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView

class GameView(
    ctx: Context,
    private val game: Game,
    private val net: Net,
    private val isHost: Boolean,
    private val hostId: String?
) : SurfaceView(ctx), SurfaceHolder.Callback, Runnable {

    @Volatile private var running = false
    private var thread: Thread? = null

    @Volatile private var tl = false
    @Volatile private var tr = false
    @Volatile private var tj = false

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val btnL = RectF()
    private val btnR = RectF()
    private val btnJ = RectF()
    private var pad = 0f

    private val colors = intArrayOf(
        Color.rgb(255, 138, 101), Color.rgb(100, 181, 246),
        Color.rgb(129, 199, 132), Color.rgb(186, 104, 200)
    )

    init {
        holder.addCallback(this)
    }

    override fun surfaceCreated(h: SurfaceHolder) {
        running = true
        thread = Thread(this).also { it.start() }
    }

    override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, hh: Int) {}

    override fun surfaceDestroyed(h: SurfaceHolder) {
        running = false
        try { thread?.join(500) } catch (e: InterruptedException) {}
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        super.onSizeChanged(w, h, ow, oh)
        val sz = h * 0.24f
        val m = h * 0.06f
        pad = m / 2f
        btnL.set(m, h - m - sz, m + sz, h - m)
        btnR.set(m * 2 + sz, h - m - sz, m * 2 + sz * 2, h - m)
        btnJ.set(w - m - sz * 1.2f, h - m - sz * 1.2f, w - m, h - m)
    }

    private fun hit(r: RectF, x: Float, y: Float): Boolean =
        x >= r.left - pad && x <= r.right + pad && y >= r.top - pad && y <= r.bottom + pad

    override fun onTouchEvent(e: MotionEvent): Boolean {
        var l = false
        var r = false
        var j = false
        val a = e.actionMasked
        if (a != MotionEvent.ACTION_UP && a != MotionEvent.ACTION_CANCEL) {
            for (i in 0 until e.pointerCount) {
                if (a == MotionEvent.ACTION_POINTER_UP && i == e.actionIndex) continue
                val x = e.getX(i)
                val y = e.getY(i)
                if (hit(btnL, x, y)) l = true
                if (hit(btnR, x, y)) r = true
                if (hit(btnJ, x, y)) j = true
            }
        }
        tl = l
        tr = r
        tj = j
        return true
    }

    override fun run() {
        val dt = 1.0 / 60.0
        var last = System.nanoTime()
        var acc = 0.0
        var tick = 0
        var lastSend = 0L
        while (running) {
            val now = System.nanoTime()
            acc += (now - last) / 1e9
            last = now
            if (acc > 0.25) acc = 0.25
            if (isHost) {
                game.setInput("host", tl, tr, tj)
                while (acc >= dt) {
                    game.step(dt.toFloat())
                    acc -= dt
                    tick++
                    if (tick % 3 == 0) net.sendAll(game.encode())
                }
            } else {
                acc = 0.0
                if (now - lastSend > 50_000_000L && hostId != null) {
                    lastSend = now
                    net.send(hostId, "I;${if (tl) 1 else 0};${if (tr) 1 else 0};${if (tj) 1 else 0}")
                }
            }
            val c = try { holder.lockCanvas() } catch (e: Exception) { null }
            if (c != null) {
                try { draw(c) } finally { holder.unlockCanvasAndPost(c) }
            }
            try { Thread.sleep(8) } catch (e: InterruptedException) {}
        }
    }

    private fun draw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val s = h / 600f
        c.drawColor(Color.rgb(135, 206, 235))
        val t = System.nanoTime() / 1e9
        synchronized(game) {
            for (p in game.players.values) {
                if (isHost) {
                    p.rx = p.x; p.ry = p.y
                } else {
                    p.rx += (p.x - p.rx) * 0.35f
                    p.ry += (p.y - p.ry) * 0.35f
                }
            }
            val lvl = game.level
            val me = game.players.values.firstOrNull { it.slot == game.mySlot }
            val vw = w / s
            var camX = (me?.rx ?: 0f) - vw / 2f
            camX = camX.coerceIn(0f, maxOf(0f, lvl.width - vw))

            paint.style = Paint.Style.FILL
            paint.color = Color.rgb(150, 215, 165)
            for (k in 0 until 7) {
                var hx = k * 420f - camX * 0.3f
                hx = ((hx % 2940f) + 2940f) % 2940f - 420f
                c.drawCircle(hx * s, 640f * s, 230f * s, paint)
            }

            c.save()
            c.scale(s, s)
            c.translate(-camX, 0f)

            for (r in lvl.platforms) {
                if (r.x + r.w < camX || r.x > camX + vw) continue
                paint.color = Color.rgb(121, 85, 72)
                c.drawRect(r.x, r.y, r.x + r.w, r.y + r.h, paint)
                paint.color = Color.rgb(76, 175, 80)
                c.drawRect(r.x, r.y, r.x + r.w, r.y + 10f, paint)
            }

            for (i in lvl.crystals.indices) {
                if (game.collected[i]) continue
                val cr = lvl.crystals[i]
                if (cr[0] < camX - 20f || cr[0] > camX + vw + 20f) continue
                val cy = cr[1] + Math.sin(t * 3 + i).toFloat() * 4f
                path.reset()
                path.moveTo(cr[0], cy - 16f)
                path.lineTo(cr[0] + 11f, cy)
                path.lineTo(cr[0], cy + 16f)
                path.lineTo(cr[0] - 11f, cy)
                path.close()
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(77, 208, 225)
                c.drawPath(path, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                paint.color = Color.WHITE
                c.drawPath(path, paint)
            }

            paint.style = Paint.Style.FILL
            for (p in game.players.values) {
                val col = colors[p.slot % 4]
                paint.color = col
                c.drawOval(p.rx - 18f, p.ry - 42f, p.rx + 18f, p.ry, paint)
                c.drawCircle(p.rx - 12f, p.ry - 44f, 7f, paint)
                c.drawCircle(p.rx + 12f, p.ry - 44f, 7f, paint)
                paint.color = Color.WHITE
                val ex = p.rx + p.face * 4f
                c.drawCircle(ex - 6f, p.ry - 28f, 4.5f, paint)
                c.drawCircle(ex + 6f, p.ry - 28f, 4.5f, paint)
                paint.color = Color.BLACK
                c.drawCircle(ex - 6f + p.face * 1.5f, p.ry - 28f, 2f, paint)
                c.drawCircle(ex + 6f + p.face * 1.5f, p.ry - 28f, 2f, paint)
                if (p.slot == game.mySlot) {
                    paint.color = Color.WHITE
                    paint.textAlign = Paint.Align.CENTER
                    paint.textSize = 22f
                    c.drawText("▼", p.rx, p.ry - 56f, paint)
                }
            }
            c.restore()

            // HUD
            val ts = h * 0.05f
            paint.textSize = ts
            paint.textAlign = Paint.Align.LEFT
            var row = 0
            for (p in game.players.values.sortedBy { it.slot }) {
                paint.color = colors[p.slot % 4]
                c.drawCircle(ts, ts * (row + 1.1f), ts * 0.4f, paint)
                paint.color = Color.WHITE
                c.drawText("${p.score}", ts * 1.8f, ts * (row + 1.5f), paint)
                row++
            }
            paint.textAlign = Paint.Align.CENTER
            paint.color = Color.WHITE
            val info = when {
                isHost -> "Уровень ${lvl.seed} · комната открыта · игроков: ${game.players.size}"
                game.players.isEmpty() -> "Ждём данные от хоста…"
                else -> "Уровень ${lvl.seed}"
            }
            c.drawText(info, w / 2f, ts * 1.4f, paint)
        }

        drawBtn(c, btnL, "◀", tl)
        drawBtn(c, btnR, "▶", tr)
        drawBtn(c, btnJ, "▲", tj)
    }

    private fun drawBtn(c: Canvas, r: RectF, label: String, pressed: Boolean) {
        paint.style = Paint.Style.FILL
        paint.color = if (pressed) Color.argb(170, 255, 255, 255) else Color.argb(90, 0, 0, 0)
        c.drawRoundRect(r, 30f, 30f, paint)
        paint.color = if (pressed) Color.BLACK else Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = r.height() * 0.45f
        c.drawText(label, r.centerX(), r.centerY() + r.height() * 0.16f, paint)
    }
}
