package com.example.seal

import android.animation.ObjectAnimator
import android.os.Bundle
import android.view.Gravity
import android.view.animation.BounceInterpolator
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import kotlin.random.Random

class Mattress(val name: String, val base: Int, val quality: Double) {
    val cost get() = (base * 0.6).toInt()          // за сколько купили
    val trueValue get() = (base * quality).toInt() // реальная цена (скрыта)
}

class MainActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences("seal", MODE_PRIVATE) }
    private var money = 0
    private var xp = 0
    private var jumpLvl = 0   // больше прыжков на матрас
    private var senseLvl = 0  // точнее оценка
    private var multLvl = 0   // бонус к продаже
    private var combo = 0
    private var m: Mattress? = null
    private var jumps = 0
    private var estimate = 0

    private val stages = listOf(
        Triple(0, "Детёныш", "🦭"),
        Triple(60, "Стажёр", "🦭🎒"),
        Triple(200, "Матрасный эксперт", "🦭✨"),
        Triple(500, "Тюлень-босс", "🦭💼"),
        Triple(1200, "Король тюленей", "🦭👑")
    )
    private fun stage() = stages.indexOfLast { xp >= it.first }

    private lateinit var tvStats: TextView
    private lateinit var tvSeal: TextView
    private lateinit var tvMat: TextView
    private lateinit var tvSay: TextView
    private lateinit var upJump: Button
    private lateinit var upSense: Button
    private lateinit var upMult: Button

    private fun upCost(l: Int) = 80 * (l + 1) * (l + 1)
    private fun maxJumps() = 2 + jumpLvl

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        money = prefs.getInt("money", 50); xp = prefs.getInt("xp", 0)
        jumpLvl = prefs.getInt("j", 0); senseLvl = prefs.getInt("s", 0); multLvl = prefs.getInt("m", 0)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 64, 32, 32)
        }
        fun tv(size: Float) = TextView(this).apply {
            textSize = size; gravity = Gravity.CENTER; root.addView(this)
        }
        fun btn(t: String, f: () -> Unit) = Button(this).apply {
            text = t; setOnClickListener { f() }; root.addView(this)
        }
        tvStats = tv(16f)
        tvSeal = tv(80f)
        tvMat = tv(20f)
        tvSay = tv(16f)
        btn("🦘 Прыгнуть на матрас!") { jump() }
        btn("💰 Продать по цене тюленя") { sell(1.0) }
        btn("😈 Накрутить +25% (риск!)") { sell(1.25) }
        btn("🐟 Покормить рыбкой (20₽, +15 опыта)") { feed() }
        upJump = btn("") { buy("j") }
        upSense = btn("") { buy("s") }
        upMult = btn("") { buy("m") }
        btn("🗑 Сбросить прогресс") { reset() }
        setContentView(ScrollView(this).apply { addView(root) })
        newMattress()
    }

    private fun newMattress() {
        val roll = Random.nextInt(100)
        val (name, base) = when {
            roll < 5 -> "👑 Золотой матрас" to 2000
            roll < 25 -> "Латексный матрас" to 700
            roll < 55 -> "Пружинный матрас" to 400
            roll < 80 -> "Ортопедический матрас" to 300
            else -> "Дешёвый поролоновый" to 120
        }
        m = Mattress(name, base, 0.5 + Random.nextDouble() * 0.9)
        jumps = 0; estimate = 0
        tvSay.text = "Тюлень: «Новый матрас! Давай попрыгаем!»"
        refresh()
    }

    private fun jump() {
        val mat = m ?: return
        if (jumps >= maxJumps()) { toast("Тюлень устал! Продавай или прокачай ласты 💪"); return }
        ObjectAnimator.ofFloat(tvSeal, "translationY", 0f, -260f, 0f).apply {
            duration = 700; interpolator = BounceInterpolator(); start()
        }
        jumps++; addXp(3)
        val spread = 0.6 / (1 + jumps * 0.6 + senseLvl * 0.4 + stage() * 0.4)
        estimate = (mat.trueValue * (1 + (Random.nextDouble() * 2 - 1) * spread)).toInt()
        val bounce = (mat.quality * 50 + Random.nextInt(-5, 6)).toInt()
        val feel = when {
            mat.quality > 1.1 -> "Ух, супер упругий!"
            mat.quality > 0.8 -> "Нормально."
            else -> "Фу, продавленный…"
        }
        tvSay.text = "Отскок: $bounce см. $feel\nТюлень: «Продавай за ~$estimate ₽ (точность ${(100 * (1 - spread)).toInt()}%)»\nПрыжков: $jumps/${maxJumps()}"
        refresh()
    }

    private fun sell(markup: Double) {
        val mat = m ?: return
        if (jumps == 0) { toast("Сначала прыгни на матрас!"); return }
        var price = (estimate * markup * (1 + multLvl * 0.1)).toInt()
        // накрутка: шанс, что покупатель заметит обман
        if (markup > 1.0) {
            val caught = Random.nextDouble() < 0.25 + (markup - 1) * (mat.quality < 0.8).let { if (it) 1.2 else 0.4 }
            if (caught) {
                price = (mat.trueValue * 0.5).toInt()
                combo = 0
                tvSay.text = "😡 Покупатель раскусил накрутку! Продано за $price ₽."
                finish(mat, price, false); return
            }
        }
        // покупатель готов платить не больше реальной цены * 1.1
        val limit = (mat.trueValue * 1.1 * (1 + multLvl * 0.1)).toInt()
        val sold = minOf(price, limit)
        val profit = sold - mat.cost
        val good = profit > 0
        if (good) combo++ else combo = 0
        val bonus = if (combo >= 3) (profit * 0.1 * combo).toInt().coerceAtLeast(0) else 0
        tvSay.text = "Продано за $sold ₽ (куплено за ${mat.cost} ₽).\nПрибыль: ${profit + bonus} ₽" +
            (if (bonus > 0) " (комбо x$combo: +$bonus ₽!)" else "") +
            "\nРеально матрас стоил ${mat.trueValue} ₽."
        finish(mat, sold + bonus, good)
    }

    private fun finish(mat: Mattress, income: Int, good: Boolean) {
        money += income - mat.cost
        addXp(if (good) 15 else 5)
        // случайное событие
        if (Random.nextInt(100) < 12) {
            val gift = Random.nextInt(20, 120)
            money += gift
            toast("🎁 Нашёл в матрасе $gift ₽!")
        }
        if (money < 0) { money = 30; toast("Банкрот! Друзья-пингвины одолжили 30 ₽ 🐧") }
        save()
        newMattress()
    }

    private fun feed() {
        if (money < 20) { toast("Не хватает денег на рыбку"); return }
        money -= 20; addXp(15); save(); refresh()
        tvSay.text = "Тюлень: «Ням-ням! 🐟»"
    }

    private fun buy(k: String) {
        val lvl = when (k) { "j" -> jumpLvl; "s" -> senseLvl; else -> multLvl }
        val c = upCost(lvl)
        if (money < c) { toast("Нужно $c ₽"); return }
        money -= c
        when (k) { "j" -> jumpLvl++; "s" -> senseLvl++; else -> multLvl++ }
        save(); refresh()
    }

    private fun addXp(n: Int) {
        val before = stage()
        xp += n
        if (stage() > before) {
            toast("✨ ЭВОЛЮЦИЯ! Теперь ты: ${stages[stage()].second}")
            ObjectAnimator.ofFloat(tvSeal, "rotation", 0f, 720f).apply { duration = 900; start() }
        }
    }

    private fun reset() {
        prefs.edit().clear().apply()
        money = 50; xp = 0; jumpLvl = 0; senseLvl = 0; multLvl = 0; combo = 0
        newMattress()
    }

    private fun save() = prefs.edit().putInt("money", money).putInt("xp", xp)
        .putInt("j", jumpLvl).putInt("s", senseLvl).putInt("m", multLvl).apply()

    private fun refresh() {
        val st = stage()
        val next = stages.getOrNull(st + 1)
        tvStats.text = "💵 $money ₽   ⭐ $xp опыта   🔥 комбо: $combo\n" +
            "Уровень: ${stages[st].second}" + (next?.let { " → ещё ${it.first - xp} до «${it.second}»" } ?: " (МАКС)")
        tvSeal.text = stages[st].third
        tvMat.text = "🛏 ${m?.name}\nЗакупка: ${m?.cost} ₽"
        upJump.text = "🦵 Сильные ласты ур.$jumpLvl (+1 прыжок) — ${upCost(jumpLvl)} ₽"
        upSense.text = "👃 Чутьё ур.$senseLvl (точнее оценка) — ${upCost(senseLvl)} ₽"
        upMult.text = "🤝 Торговец ур.$multLvl (+10% к цене) — ${upCost(multLvl)} ₽"
        save()
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
