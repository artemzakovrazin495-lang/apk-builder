package com.example.fluffy

import java.util.Random

class Rect(val x: Float, val y: Float, val w: Float, val h: Float)

class Player(val id: String, val slot: Int) {
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var face = 1
    var onGround = false
    var left = false
    var right = false
    var jump = false
    var score = 0
    var safeX = 0f
    var safeY = 0f
    var rx = 0f
    var ry = 0f
}

class Level(val seed: Long) {
    val platforms = ArrayList<Rect>()
    val crystals = ArrayList<FloatArray>()
    var width = 0f

    init {
        val r = Random(seed * 7919L + 13L)
        platforms.add(Rect(0f, 520f, 520f, 80f))
        var x = 520f
        for (n in 0 until 10) {
            x += 70f + r.nextInt(70)
            val len = 280f + r.nextInt(300)
            platforms.add(Rect(x, 520f, len, 80f))
            val step = 150f + r.nextInt(60)
            var cx = x + 60f
            while (cx < x + len - 40f) {
                crystals.add(floatArrayOf(cx, 480f))
                cx += step
            }
            if (r.nextInt(100) < 75) {
                val pw = 140f
                val px = x + 30f + r.nextInt((len - pw - 60f).toInt().coerceAtLeast(1))
                val py = 400f + r.nextInt(50)
                platforms.add(Rect(px, py, pw, 20f))
                crystals.add(floatArrayOf(px + pw / 2f, py - 40f))
            }
            x += len
        }
        width = x + 150f
    }
}

class Game {
    @Volatile var mySlot = -1
    var level = Level(1L)
    var collected = BooleanArray(level.crystals.size)
    val players = LinkedHashMap<String, Player>()

    private fun resetPos(p: Player) {
        p.x = 60f + p.slot * 40f
        p.y = 500f
        p.vx = 0f
        p.vy = 0f
        p.safeX = p.x
        p.safeY = 520f
        p.rx = p.x
        p.ry = p.y
    }

    @Synchronized
    fun addPlayer(id: String): Int {
        val used = HashSet<Int>()
        for (p in players.values) used.add(p.slot)
        var slot = 0
        while (used.contains(slot)) slot++
        val p = Player(id, slot)
        resetPos(p)
        players[id] = p
        return slot
    }

    @Synchronized
    fun removePlayer(id: String) {
        players.remove(id)
    }

    @Synchronized
    fun setInput(id: String, l: Boolean, r: Boolean, j: Boolean) {
        val p = players[id] ?: return
        p.left = l
        p.right = r
        p.jump = j
    }

    @Synchronized
    fun step(dt: Float) {
        for (p in players.values) {
            var ax = 0
            if (p.left) ax -= 1
            if (p.right) ax += 1
            p.vx = ax * 240f
            if (ax != 0) p.face = ax
            if (p.jump && p.onGround) {
                p.vy = -620f
                p.onGround = false
            }
            p.vy += 1500f * dt
            p.x = (p.x + p.vx * dt).coerceIn(14f, level.width)
            val prevY = p.y
            p.y += p.vy * dt
            p.onGround = false
            if (p.vy >= 0f) {
                for (r in level.platforms) {
                    if (p.x + 12f > r.x && p.x - 12f < r.x + r.w && prevY <= r.y + 1f && p.y >= r.y) {
                        p.y = r.y
                        p.vy = 0f
                        p.onGround = true
                        if (r.h > 30f && p.x - r.x > 40f && r.x + r.w - p.x > 40f) {
                            p.safeX = p.x
                            p.safeY = r.y
                        }
                        break
                    }
                }
            }
            if (p.y > 760f) {
                p.x = p.safeX
                p.y = p.safeY - 4f
                p.vy = 0f
            }
            for (i in level.crystals.indices) {
                if (collected[i]) continue
                val c = level.crystals[i]
                if (Math.abs(p.x - c[0]) < 30f && Math.abs((p.y - 20f) - c[1]) < 40f) {
                    collected[i] = true
                    p.score++
                }
            }
        }
        var all = true
        for (c in collected) if (!c) all = false
        if (all) nextLevel()
    }

    private fun nextLevel() {
        level = Level(level.seed + 1)
        collected = BooleanArray(level.crystals.size)
        for (p in players.values) resetPos(p)
    }

    @Synchronized
    fun encode(): String {
        val sb = StringBuilder("S;").append(level.seed).append(';')
        for (c in collected) sb.append(if (c) '1' else '0')
        sb.append(';')
        var first = true
        for (p in players.values) {
            if (!first) sb.append('|')
            first = false
            sb.append(p.slot).append(',').append(p.x.toInt()).append(',')
                .append(p.y.toInt()).append(',').append(p.face).append(',').append(p.score)
        }
        return sb.toString()
    }

    @Synchronized
    fun applyState(s: String) {
        val parts = s.split(";")
        if (parts.size < 4) return
        val seed = parts[1].toLongOrNull() ?: return
        if (seed != level.seed) {
            level = Level(seed)
            collected = BooleanArray(level.crystals.size)
        }
        val bits = parts[2]
        if (bits.length == collected.size) {
            for (i in bits.indices) collected[i] = bits[i] == '1'
        }
        val seen = HashSet<String>()
        if (parts[3].isNotEmpty()) {
            for (e in parts[3].split("|")) {
                val f = e.split(",")
                if (f.size < 5) continue
                val slot = f[0].toIntOrNull() ?: continue
                val id = slot.toString()
                seen.add(id)
                var p = players[id]
                val nx = f[1].toFloatOrNull() ?: 0f
                val ny = f[2].toFloatOrNull() ?: 0f
                if (p == null) {
                    p = Player(id, slot)
                    p.rx = nx
                    p.ry = ny
                    players[id] = p
                }
                p.x = nx
                p.y = ny
                p.face = f[3].toIntOrNull() ?: 1
                p.score = f[4].toIntOrNull() ?: 0
            }
        }
        players.keys.retainAll(seen)
    }
}
