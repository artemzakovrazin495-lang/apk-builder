package com.example.seal

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var game: Game
    private lateinit var gl: SealGLView
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var tvMoney: TextView
    private lateinit var tvIncome: TextView
    private lateinit var tvLevel: TextView
    private lateinit var tvBubble: TextView
    private lateinit var tvInfo: TextView
    private lateinit var tvEvo: TextView
    private lateinit var pbXp: ProgressBar
    private lateinit var btnRebirth: Button
    private val upDescs = ArrayList<TextView>()
    private val upBtns = ArrayList<Button>()
    private val outBtns = ArrayList<Button>()
    private val skinBtns = ArrayList<Button>()
    private val stageRows = ArrayList<TextView>()
    private val panels = ArrayList<View>()
    private val tabs = ArrayList<TextView>()

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun col(s: String) = Color.parseColor(s)
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    private fun rounded(color: Int, r: Int): GradientDrawable = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(r).toFloat()
    }

    private fun chunky(color: Int): LayerDrawable {
        val darker = Color.rgb((Color.red(color) * 0.65).toInt(), (Color.green(color) * 0.65).toInt(), (Color.blue(color) * 0.65).toInt())
        val ld = LayerDrawable(arrayOf<android.graphics.drawable.Drawable>(rounded(darker, 16), rounded(color, 16)))
        ld.setLayerInset(1, 0, 0, 0, dp(4))
        return ld
    }

    private fun btn(text: String, color: String, onClick: () -> Unit): Button = Button(this).apply {
        this.text = text
        isAllCaps = false
        setTextColor(Color.WHITE)
        textSize = 15f
        typeface = Typeface.DEFAULT_BOLD
        background = chunky(col(color))
        stateListAnimator = null
        setPadding(dp(10), dp(6), dp(10), dp(10))
        setOnClickListener { onClick() }
    }

    private fun lp(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)
    private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    private fun text(size: Float, color: String, bold: Boolean = false) = TextView(this).apply {
        textSize = size; setTextColor(col(color)); if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun act(s: String) {
        tvBubble.text = s
        refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        game = Game(this)
        game.onMsg = { toast(it) }
        game.onEvolve = { s ->
            tvBubble.text = "✨ ЭВОЛЮЦИЯ! Теперь ты: ${STAGE_NAME[s]}"
            toast("✨ ЭВОЛЮЦИЯ: ${STAGE_NAME[s]}")
        }

        val root = FrameLayout(this)
        gl = SealGLView(this)
        gl.onTap = { act(game.jump()) }
        root.addView(gl, FrameLayout.LayoutParams(MATCH, MATCH))

        val ui = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // верхняя панель
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(10), dp(44), dp(10), 0) }
        val moneyCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = rounded(col("#EEFFFFFF"), 18)
            setPadding(dp(12), dp(6), dp(12), dp(6))
        }
        tvMoney = text(20f, "#2E7D32", true); tvIncome = text(12f, "#607D8B")
        moneyCard.addView(tvMoney); moneyCard.addView(tvIncome)
        val lvlCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = rounded(col("#EEFFFFFF"), 18)
            setPadding(dp(12), dp(6), dp(12), dp(6))
        }
        tvLevel = text(14f, "#4527A0", true)
        pbXp = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000; progressTintList = ColorStateList.valueOf(col("#7C4DFF"))
        }
        lvlCard.addView(tvLevel); lvlCard.addView(pbXp, lp(MATCH, dp(10)))
        top.addView(moneyCard, lp(0, WRAP, 1f).apply { rightMargin = dp(6) })
        top.addView(lvlCard, lp(0, WRAP, 1.3f))
        ui.addView(top)

        tvBubble = text(14f, "#222222").apply {
            background = rounded(col("#EEFFFFFF"), 16); setPadding(dp(12), dp(8), dp(12), dp(8))
            text = "Тюлень: «Новый матрас! Прыгай — тапни по сцене или кнопку»"
        }
        ui.addView(tvBubble, lp(MATCH, WRAP).apply { setMargins(dp(10), dp(8), dp(10), 0) })
        ui.addView(View(this), lp(MATCH, 0, 1f))

        // нижняя панель
        val panelBox = FrameLayout(this).apply { background = rounded(col("#F3EEFF"), 24) }
        panels.add(buildMain()); panels.add(buildUpgrades()); panels.add(buildOutfits()); panels.add(buildEvo())
        for (p in panels) panelBox.addView(p, FrameLayout.LayoutParams(MATCH, MATCH))
        val ph = (resources.displayMetrics.heightPixels * 0.40).toInt()
        ui.addView(panelBox, lp(MATCH, ph).apply { setMargins(dp(6), 0, dp(6), dp(4)) })

        val tabBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setBackgroundColor(col("#2D1B69")); setPadding(dp(4), dp(4), dp(4), dp(4)) }
        listOf("🏠\nИгра", "⬆️\nПрокачка", "🎩\nНаряды", "🦭\nЭволюция").forEachIndexed { i, s ->
            val tv = TextView(this).apply {
                text = s; gravity = Gravity.CENTER; textSize = 12f; setTextColor(Color.WHITE)
                setPadding(0, dp(6), 0, dp(6)); setOnClickListener { switchTab(i) }
            }
            tabs.add(tv); tabBar.addView(tv, lp(0, WRAP, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        }
        ui.addView(tabBar, lp(MATCH, WRAP))
        root.addView(ui, FrameLayout.LayoutParams(MATCH, MATCH))

        // невидимая секретная кнопка: правый верхний угол
        val secret = View(this).apply { setOnClickListener { askCode() } }
        root.addView(secret, FrameLayout.LayoutParams(dp(90), dp(44), Gravity.TOP or Gravity.END))

        setContentView(root)
        switchTab(0)
        refresh()
    }

    private fun switchTab(i: Int) {
        panels.forEachIndexed { k, p -> p.visibility = if (k == i) View.VISIBLE else View.GONE }
        tabs.forEachIndexed { k, t -> t.background = if (k == i) rounded(col("#7C4DFF"), 14) else null }
    }

    private fun buildMain(): View {
        val c = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), dp(10), dp(10), dp(6)) }
        tvInfo = text(14f, "#311B92", true)
        c.addView(tvInfo, lp(MATCH, WRAP).apply { bottomMargin = dp(6) })
        fun row(a: View, b: View) {
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            r.addView(a, lp(0, dp(58), 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
            r.addView(b, lp(0, dp(58), 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
            c.addView(r)
        }
        row(btn("🦘 ПРЫГНУТЬ", "#2196F3") { act(game.jump()) }, btn("💰 ПРОДАТЬ", "#43A047") { act(game.sell(1.0)) })
        row(btn("😈 Накрутить +25%", "#FB8C00") { act(game.sell(1.25)) }, btn("🐟 Покормить", "#E91E63") { act(game.feed()) })
        return c
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        background = rounded(Color.WHITE, 18); setPadding(dp(10), dp(8), dp(10), dp(8))
    }

    private fun cardLp() = lp(MATCH, WRAP).apply { setMargins(0, 0, 0, dp(6)) }

    private fun scroller(col: LinearLayout): View = ScrollView(this).apply { addView(col) }

    private fun listCol() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(8), dp(8), dp(8), dp(8)) }

    private fun buildUpgrades(): View {
        val colm = listCol()
        UPGS.forEachIndexed { i, u ->
            val r = card()
            r.addView(TextView(this).apply { text = u.emoji; textSize = 28f; setPadding(0, 0, dp(10), 0) })
            val mid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            mid.addView(text(15f, "#311B92", true).apply { text = u.name })
            val d = text(12f, "#555555"); upDescs.add(d); mid.addView(d)
            r.addView(mid, lp(0, WRAP, 1f))
            val b = btn("", "#43A047") { if (!game.buyUp(i)) toast("Не хватает денег или максимум") ; refresh() }
            upBtns.add(b)
            r.addView(b, lp(dp(104), dp(48)))
            colm.addView(r, cardLp())
        }
        return scroller(colm)
    }

    private fun buildOutfits(): View {
        val colm = listCol()
        for (o in OUTFITS) {
            val r = card()
            r.addView(text(16f, "#311B92", true).apply { text = o.second }, lp(0, WRAP, 1f))
            val b = btn("", "#7C4DFF") { if (!game.buyOutfit(o.first, o.third)) toast("Не хватает денег"); refresh() }
            outBtns.add(b); r.addView(b, lp(dp(112), dp(48)))
            colm.addView(r, cardLp())
        }
        for (s in SKINS) {
            val r = card()
            r.addView(text(16f, "#311B92", true).apply { text = "Скин: ${s.second}" }, lp(0, WRAP, 1f))
            val b = btn("", "#00ACC1") { if (!game.buySkin(s.first, s.third)) toast("Не хватает денег"); refresh() }
            skinBtns.add(b); r.addView(b, lp(dp(112), dp(48)))
            colm.addView(r, cardLp())
        }
        return scroller(colm)
    }

    private fun buildEvo(): View {
        val colm = listCol()
        tvEvo = text(15f, "#311B92", true).apply { background = rounded(Color.WHITE, 18); setPadding(dp(12), dp(10), dp(12), dp(10)) }
        colm.addView(tvEvo, cardLp())
        STAGE_NAME.forEachIndexed { i, _ ->
            val t = text(14f, "#333333").apply { background = rounded(Color.WHITE, 14); setPadding(dp(12), dp(8), dp(12), dp(8)) }
            stageRows.add(t); colm.addView(t, cardLp())
        }
        btnRebirth = btn("🔄 Перерождение", "#E53935") {
            if (game.doRebirth()) { toast("Перерождение! Доход +25% навсегда"); tvBubble.text = "🔄 Ты переродился!" } else toast("Нужна стадия «${STAGE_NAME[6]}»")
            refresh()
        }
        colm.addView(btnRebirth, lp(MATCH, dp(56)))
        return scroller(colm)
    }

    private fun refresh() {
        val st = game.stage()
        tvMoney.text = "💵 ${fmt(game.money)} ₽"
        tvIncome.text = "+${fmt(game.perSec().toLong())} ₽/сек  🔄${game.rebirths}"
        val next = STAGE_XP.getOrNull(st + 1)
        tvLevel.text = "${STAGE_NAME[st]}  ⭐${fmt(game.xp)}"
        pbXp.progress = if (next == null) 1000 else (1000 * (game.xp - STAGE_XP[st]) / (next - STAGE_XP[st])).toInt()
        val m = game.mat
        tvInfo.text = "🛏 ${m.name}   закупка ${fmt(m.cost)} ₽\n🦘 ${game.jumps}/${game.maxJumps()}   🔥 комбо ×${game.combo}" +
            (if (game.estimate > 0) "   💬 ~${fmt(game.estimate)} ₽" else "")
        UPGS.forEachIndexed { i, u ->
            val l = game.up[i]
            upDescs[i].text = "ур. $l/${u.max} • ${u.desc(l)}"
            val maxed = l >= u.max
            upBtns[i].text = if (maxed) "МАКС" else "${fmt(game.upCost(i))} ₽"
            upBtns[i].alpha = if (!maxed && game.money >= game.upCost(i)) 1f else 0.5f
        }
        OUTFITS.forEachIndexed { i, o ->
            outBtns[i].text = when {
                game.outfitOwned and o.first == 0 -> "${fmt(o.third)} ₽"
                game.outfitOn and o.first != 0 -> "Снять"
                else -> "Надеть"
            }
        }
        SKINS.forEachIndexed { i, s ->
            skinBtns[i].text = when {
                game.skinsOwned and (1 shl s.first) == 0 -> "${fmt(s.third)} ₽"
                game.skin == s.first -> "Снять"
                else -> "Выбрать"
            }
        }
        tvEvo.text = "Сейчас: ${STAGE_NAME[st]}\nОпыт: ${fmt(game.xp)}" + (next?.let { " / ${fmt(it)}" } ?: " (МАКС)") +
            "\nПерерождений: ${game.rebirths} (доход +${25 * game.rebirths}%)"
        STAGE_NAME.forEachIndexed { i, n ->
            stageRows[i].text = (if (st >= i) "✅ " else "🔒 ") + n + "  —  ${fmt(STAGE_XP[i])} опыта"
        }
        btnRebirth.alpha = if (game.canRebirth()) 1f else 0.5f
    }

    private fun askCode() {
        val et = EditText(this).apply {
            hint = "Секретный код"; setSingleLine()
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
        }
        AlertDialog.Builder(this).setTitle("🔐 Секретный код").setView(et)
            .setPositiveButton("OK") { _, _ ->
                val r = game.tryCode(et.text.toString())
                toast(r ?: "❌ Неверный код")
                refresh()
            }
            .setNegativeButton("Отмена", null).show()
    }

    private val loop = object : Runnable {
        override fun run() {
            game.tick(); refresh()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onResume() { super.onResume(); gl.onResume(); handler.postDelayed(loop, 1000) }
    override fun onPause() { super.onPause(); gl.onPause(); handler.removeCallbacks(loop); game.save() }
}
