package com.example.seal

import android.content.Context
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

object Fx {
    const val GIANT = 1; const val TINY = 2; const val RAINBOW = 4; const val MOON = 8
    const val DISCO = 16; const val NIGHT = 32; const val SPIN = 64; const val FATMAT = 128; const val TURBO = 256
}

object Scene {
    @Volatile var stage = 0
    @Volatile var skin = 0
    @Volatile var outfit = 0
    @Volatile var flags = 0
    @Volatile var jumpStart = 0L
    @Volatile var slideStart = 0L
    @Volatile var saleStart = 0L
    @Volatile var matColor: FloatArray = floatArrayOf(1f, 0.9f, 0.5f)
}

class Upg(val emoji: String, val name: String, val base: Long, val max: Int, val desc: (Int) -> String)

val UPGS = listOf(
    Upg("🦵", "Сильные ласты", 100, 20) { "Макс. прыжков на матрас: ${2 + it}" },
    Upg("👃", "Чутьё", 120, 30) { "Оценка точнее (ур. $it)" },
    Upg("🤝", "Торговец", 150, 50) { "Цена продажи +${it * 8}%" },
    Upg("🍀", "Удача", 200, 25) { "Дорогие матрасы выпадают чаще" },
    Upg("🐧", "Пингвин-помощник", 250, 50) { "Доход ${it * 2} ₽/сек" },
    Upg("📹", "Блог тюленя", 600, 50) { "Подписчики приносят ${it * 5} ₽/сек" },
    Upg("🤸", "Батут", 180, 30) { "Опыт +${it * 10}%" },
    Upg("🏪", "Ларёк", 300, 20) { "Закупка дешевле на ${it * 3}%" },
    Upg("😎", "Харизма", 220, 15) { "Накрутку замечают реже" },
    Upg("👑", "Золотой нос", 500, 20) { "Шанс золотого матраса ${3 + it}%" },
    Upg("🔥", "Комбо-мастер", 400, 20) { "Бонус комбо +${it * 2}%" },
    Upg("🤖", "Автоматика", 1500, 20) {
        if (it == 0) "Тюлень играет сам (выкл)" else "Авто-игра раз в ${String.format("%.1f", max(1.0, 8.0 - 0.35 * it))} сек"
    }
)

val STAGE_XP = longArrayOf(0, 60, 200, 500, 1200, 3000, 7000, 15000)
val STAGE_NAME = arrayOf("Детёныш", "Стажёр", "Матрасный эксперт", "Тюлень-босс", "Король тюленей", "Легенда", "Космо-тюлень", "Бог матрасов")
val KIND_NAME = arrayOf("Дешёвый поролоновый", "Ортопедический", "Пружинный", "Латексный", "👑 Золотой матрас")
val KIND_BASE = longArrayOf(120, 300, 400, 700, 2000)
val KIND_COLOR = arrayOf(
    floatArrayOf(1f, 0.9f, 0.5f), floatArrayOf(0.85f, 0.9f, 1f), floatArrayOf(0.9f, 0.35f, 0.35f),
    floatArrayOf(0.4f, 0.85f, 0.5f), floatArrayOf(1f, 0.84f, 0.2f)
)
val OUTFITS = listOf(Triple(1, "🧢 Кепка", 500L), Triple(2, "🕶 Очки", 1500L), Triple(8, "🧣 Шарф", 800L),
    Triple(16, "🦸 Плащ", 5000L), Triple(4, "👑 Корона", 10000L))
val SKINS = listOf(Triple(1, "🌸 Розовый", 2000L), Triple(2, "🟢 Зелёный", 2000L), Triple(6, "🔵 Синий", 2500L),
    Triple(3, "⚫ Чёрный", 3000L), Triple(4, "🟡 Золотой", 20000L), Triple(5, "🌈 Радужный", 50000L))

fun fmt(n: Long): String {
    val a = abs(n).toDouble()
    val s = if (n < 0) "-" else ""
    return s + when {
        a >= 1e12 -> String.format("%.2fТ", a / 1e12)
        a >= 1e9 -> String.format("%.2fМрд", a / 1e9)
        a >= 1e6 -> String.format("%.2fМ", a / 1e6)
        a >= 1e4 -> String.format("%.1fК", a / 1e3)
        else -> a.toLong().toString()
    }
}

class Mattress(val kind: Int, val name: String, val base: Long, var quality: Double, val cost: Long) {
    val trueValue: Long get() = (base * quality).toLong()
}

class Game(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("seal3d", Context.MODE_PRIVATE)
    var money = 100L
    var xp = 0L
    var rebirths = 0
    var combo = 0
    val up = IntArray(UPGS.size)
    var outfitOwned = 0
    var outfitOn = 0
    var skinsOwned = 1
    var skin = 0
    var flags = 0
    var cheatMult = 1.0
    var cheatXp = 1.0
    var cheatPassive = 1.0
    var freeBuys = 0
    var noCatch = 0
    var bonusJumps = 0
    private var forcedKind = -1
    private val codesUsed = mutableSetOf<String>()
    lateinit var mat: Mattress
    var jumps = 0
    var estimate = 0L
    var onMsg: ((String) -> Unit)? = null
    var onEvolve: ((Int) -> Unit)? = null
    private var autoAcc = 0.0

    init { load(); newMattress(false); syncScene() }

    fun stage(): Int = max(0, STAGE_XP.indexOfLast { xp >= it })
    fun maxJumps() = 2 + up[0] + bonusJumps
    fun pm() = (1 + up[2] * 0.08) * (1 + 0.25 * rebirths) * cheatMult
    fun upCost(i: Int): Long = (UPGS[i].base * 1.55.pow(up[i].toDouble())).toLong()
    fun perSec(): Double = (up[4] * 2 + up[5] * 5) * (1 + stage() * 0.6) * (1 + 0.25 * rebirths) * cheatPassive
    fun autoInterval(): Double = if (up[11] == 0) 0.0 else max(1.0, 8.0 - 0.35 * up[11])
    fun canRebirth() = xp >= STAGE_XP[6]
    fun msg(s: String) { onMsg?.invoke(s) }

    fun syncScene() {
        Scene.stage = stage(); Scene.skin = skin; Scene.outfit = outfitOn; Scene.flags = flags
    }

    private fun rollKind(): Int {
        if (Random.nextInt(100) < 3 + up[9]) return 4
        val r = Random.nextInt(100) - up[3] * 2
        return when { r < 15 -> 3; r < 40 -> 2; r < 70 -> 1; else -> 0 }
    }

    fun newMattress(slide: Boolean = true) {
        val kind = if (forcedKind >= 0) forcedKind else rollKind()
        forcedKind = -1
        val base = (KIND_BASE[kind] * (1 + stage() * 0.6)).toLong()
        var cost = (base * 0.6 * (1 - min(0.6, up[7] * 0.03))).toLong()
        if (freeBuys > 0) { freeBuys--; cost = 0 }
        mat = Mattress(kind, KIND_NAME[kind], base, 0.5 + Random.nextDouble() * 0.9, cost)
        jumps = 0; estimate = 0; bonusJumps = 0
        Scene.matColor = KIND_COLOR[kind]
        Scene.slideStart = if (slide) System.nanoTime() else 0L
    }

    fun jump(): String {
        if (jumps >= maxJumps()) return "Тюлень устал! Продавай или прокачай ласты 💪"
        jumps++
        Scene.jumpStart = System.nanoTime()
        giveXp(3)
        val spread = 0.6 / (1 + jumps * 0.6 + up[1] * 0.25 + stage() * 0.4)
        estimate = max(1L, (mat.trueValue * (1 + (Random.nextDouble() * 2 - 1) * spread)).toLong())
        val bounce = (mat.quality * 50 + Random.nextInt(-5, 6)).toInt()
        val feel = when {
            mat.quality > 1.1 -> "Ух, супер упругий!"
            mat.quality > 0.8 -> "Нормально."
            else -> "Фу, продавленный…"
        }
        return "Отскок: $bounce см. $feel\nОценка: ~${fmt(estimate)} ₽ (точность ${(100 * (1 - spread)).toInt()}%)\nПрыжков: $jumps/${maxJumps()}"
    }

    fun sell(markup: Double): String {
        if (jumps == 0) return "Сначала прыгни на матрас!"
        val mt = mat
        val trueV = mt.trueValue
        var caught = false
        if (markup > 1.0) {
            if (noCatch > 0) noCatch--
            else {
                val chance = max(0.03, 0.25 + 0.25 * (if (mt.quality < 0.8) 1.2 else 0.4) - up[8] * 0.02)
                if (Random.nextDouble() < chance) caught = true
            }
        }
        if (caught) {
            val sold = (trueV * 0.5 * pm()).toLong()
            combo = 0
            finish(mt, sold, false)
            return "😡 Покупатель раскусил накрутку! Продано за ${fmt(sold)} ₽."
        }
        val price = (estimate * markup).toLong()
        val limit = (trueV * 1.1).toLong()
        val sold = (min(price, limit) * pm()).toLong()
        val profit = sold - mt.cost
        val good = profit > 0
        if (good) combo++ else combo = 0
        val bonus = if (combo >= 3) (profit * (0.1 + 0.02 * up[10]) * combo).toLong().coerceAtLeast(0L) else 0L
        val text = "Продано за ${fmt(sold)} ₽ (закупка ${fmt(mt.cost)} ₽).\nПрибыль: ${fmt(profit + bonus)} ₽" +
            (if (bonus > 0) " (комбо x$combo: +${fmt(bonus)})" else "") +
            "\nНа самом деле «${mt.name}» стоил ${fmt(trueV)} ₽."
        finish(mt, sold + bonus, good)
        return text
    }

    private fun finish(mt: Mattress, income: Long, good: Boolean) {
        money += income - mt.cost
        giveXp(if (good) 15 else 5)
        Scene.saleStart = System.nanoTime()
        if (Random.nextInt(100) < 12) {
            val gift = Random.nextLong(20, 120) * (1 + stage())
            money += gift
            msg("🎁 Нашёл в матрасе ${fmt(gift)} ₽!")
        }
        if (money < 0) { money = 30; msg("Банкрот! Друзья-пингвины одолжили 30 ₽ 🐧") }
        save()
        newMattress()
    }

    fun feed(): String {
        val cost = 20L * (stage() + 1)
        if (money < cost) return "Не хватает денег на рыбку (${fmt(cost)} ₽)"
        money -= cost
        giveXp(15L * (stage() + 1))
        return "Тюлень: «Ням-ням! 🐟»"
    }

    fun buyUp(i: Int): Boolean {
        if (up[i] >= UPGS[i].max) return false
        val c = upCost(i)
        if (money < c) return false
        money -= c; up[i]++; save(); return true
    }

    fun giveXp(n: Long) {
        giveXpRaw(max(1L, (n * (1 + up[6] * 0.1) * cheatXp).toLong()))
    }

    fun giveXpRaw(n: Long) {
        val before = stage()
        xp += n
        val after = stage()
        if (after > before) {
            syncScene()
            Scene.saleStart = System.nanoTime()
            onEvolve?.invoke(after)
        }
    }

    fun tick() {
        money += perSec().toLong()
        val iv = autoInterval()
        if (iv > 0) {
            autoAcc += 1.0
            if (autoAcc >= iv) {
                autoAcc = 0.0
                msg(if (jumps < maxJumps()) jump() else sell(1.0))
            }
        }
    }

    fun doRebirth(): Boolean {
        if (!canRebirth()) return false
        rebirths++; money = 100; xp = 0; combo = 0
        up.fill(0)
        newMattress(); syncScene(); save()
        return true
    }

    // ---------- наряды ----------
    fun buyOutfit(bit: Int, cost: Long): Boolean {
        if (outfitOwned and bit != 0) { outfitOn = outfitOn xor bit; syncScene(); save(); return true }
        if (money < cost) return false
        money -= cost; outfitOwned = outfitOwned or bit; outfitOn = outfitOn or bit
        syncScene(); save(); return true
    }

    fun buySkin(i: Int, cost: Long): Boolean {
        val bit = 1 shl i
        if (skinsOwned and bit != 0) { skin = if (skin == i) 0 else i; syncScene(); save(); return true }
        if (money < cost) return false
        money -= cost; skinsOwned = skinsOwned or bit; skin = i
        syncScene(); save(); return true
    }

    // ---------- для чит-кодов ----------
    fun addMoney(n: Long) { money += n }
    fun gotoStage(s: Int) {
        val i = s.coerceIn(0, STAGE_XP.size - 1)
        if (xp < STAGE_XP[i]) giveXpRaw(STAGE_XP[i] - xp)
    }
    fun addUp(i: Int, n: Int) { up[i] = min(UPGS[i].max, up[i] + n) }
    fun maxUp(i: Int) { up[i] = UPGS[i].max }
    fun allUp(n: Int) { for (i in up.indices) addUp(i, n) }
    fun maxAll() { for (i in up.indices) maxUp(i) }
    fun setFlag(bit: Int, on: Boolean) { flags = if (on) flags or bit else flags and bit.inv(); syncScene() }
    fun clearFlags() { flags = 0; syncScene() }
    fun giveOutfit(bit: Int) { outfitOwned = outfitOwned or bit; outfitOn = outfitOn or bit; syncScene() }
    fun giveAllOutfits() { for (o in OUTFITS) giveOutfit(o.first) }
    fun undress() { outfitOn = 0; syncScene() }
    fun giveSkin(i: Int) { skinsOwned = skinsOwned or (1 shl i); skin = i; syncScene() }
    fun allSkins() { for (s in SKINS) skinsOwned = skinsOwned or (1 shl s.first); syncScene() }
    fun setSkin(i: Int) { skin = i; syncScene() }
    fun replaceMat(kind: Int) { forcedKind = kind; newMattress() }
    fun perfect() { mat.quality = 1.4 }
    fun xray() { jumps = max(jumps, 1); estimate = mat.trueValue }
    fun coinRain() { Scene.saleStart = System.nanoTime() }
    fun dance() { Scene.jumpStart = System.nanoTime() }
    fun resetMods() { cheatMult = 1.0; cheatXp = 1.0; cheatPassive = 1.0 }

    fun resetAll() {
        prefs.edit().clear().apply()
        money = 100; xp = 0; rebirths = 0; combo = 0; up.fill(0)
        outfitOwned = 0; outfitOn = 0; skinsOwned = 1; skin = 0; flags = 0
        cheatMult = 1.0; cheatXp = 1.0; cheatPassive = 1.0
        freeBuys = 0; noCatch = 0; codesUsed.clear()
        newMattress(); syncScene()
    }

    fun tryCode(raw: String): String? {
        val code = raw.trim().uppercase().replace(" ", "")
        val c = CHEATS.firstOrNull { it.code == code } ?: return null
        c.run(this)
        codesUsed.add(code)
        syncScene(); save()
        return "✅ ${c.desc}"
    }

    fun codesFound() = codesUsed.size

    fun save() {
        prefs.edit().putLong("money", money).putLong("xp", xp).putInt("reb", rebirths)
            .putString("up", up.joinToString(","))
            .putInt("oo", outfitOwned).putInt("on", outfitOn).putInt("so", skinsOwned).putInt("skin", skin)
            .putInt("flags", flags)
            .putString("cm", cheatMult.toString()).putString("cx", cheatXp.toString()).putString("cp", cheatPassive.toString())
            .putStringSet("codes", codesUsed).apply()
    }

    private fun load() {
        money = prefs.getLong("money", 100); xp = prefs.getLong("xp", 0); rebirths = prefs.getInt("reb", 0)
        prefs.getString("up", null)?.split(",")?.forEachIndexed { i, s -> if (i < up.size) up[i] = s.toIntOrNull() ?: 0 }
        outfitOwned = prefs.getInt("oo", 0); outfitOn = prefs.getInt("on", 0)
        skinsOwned = prefs.getInt("so", 1); skin = prefs.getInt("skin", 0); flags = prefs.getInt("flags", 0)
        cheatMult = prefs.getString("cm", "1.0")?.toDoubleOrNull() ?: 1.0
        cheatXp = prefs.getString("cx", "1.0")?.toDoubleOrNull() ?: 1.0
        cheatPassive = prefs.getString("cp", "1.0")?.toDoubleOrNull() ?: 1.0
        prefs.getStringSet("codes", null)?.let { codesUsed.addAll(it) }
    }
}
