package com.noxis.external

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var panel: View? = null
    private val orange = Color.rgb(255, 132, 34)
    private val bg = Color.rgb(17, 17, 18)
    private val card = Color.rgb(31, 30, 29)
    private var currentTab = "AIM"
    private var selectedZone = "Head"
    private var selectedTrajectory = "360"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (panel == null) showPanel()
        return START_STICKY
    }

    private fun showPanel() {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 12, 14, 12)
            background = rounded(bg, 20)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = label("NOXIS  /  EXTERNAL", 15f, orange, true)
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        val close = label("×", 25f, Color.WHITE, true).apply {
            setPadding(12, 0, 4, 0)
            setOnClickListener { stopSelf() }
        }
        header.addView(close)
        root.addView(header)

        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 12, 0, 10)
        }
        listOf("AIM", "ВИЗУАЛ", "ИГРА", "ДРУГОЕ").forEach { tab ->
            val t = label(tab, 10f, if (tab == currentTab) orange else Color.LTGRAY, true).apply {
                gravity = Gravity.CENTER
                setPadding(7, 9, 7, 9)
                setOnClickListener {
                    currentTab = tab
                    refreshContent()
                }
            }
            tabs.addView(t, LinearLayout.LayoutParams(0, -2, 1f))
        }
        root.addView(tabs)

        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.tag = "content"
        root.addView(content)

        val drag = View.OnTouchListener { _, event ->
            val lp = panel?.layoutParams as? WindowManager.LayoutParams
            if (lp != null) {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        dragX = event.rawX
                        dragY = event.rawY
                        startX = lp.x
                        startY = lp.y
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        lp.x = startX + (event.rawX - dragX).toInt()
                        lp.y = startY + (event.rawY - dragY).toInt()
                        wm.updateViewLayout(panel, lp)
                        true
                    }
                    else -> true
                }
            } else false
        }
        header.setOnTouchListener(drag)

        val params = WindowManager.LayoutParams(
            (resources.displayMetrics.widthPixels * 0.88f).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 70
        }
        panel = root
        wm.addView(root, params)
        refreshContent()
    }

    private var dragX = 0f
    private var dragY = 0f
    private var startX = 0
    private var startY = 0

    private fun refreshContent() {
        val root = panel as? LinearLayout ?: return
        val content = root.findViewWithTag<LinearLayout>("content") ?: return
        content.removeAllViews()
        when (currentTab) {
            "AIM" -> buildAim(content)
            "ВИЗУАЛ" -> {
                section(content, "ТРЕНИРОВОЧНЫЙ ПРИЦЕЛ")
                toggle(content, "Показывать прицел")
                section(content, "ОФОРМЛЕНИЕ")
                choice(content, listOf("Оранжевый", "Белый", "Красный"), "Оранжевый")
            }
            "ИГРА" -> {
                section(content, "ИНСТРУМЕНТЫ")
                toggle(content, "Таймер раунда")
                toggle(content, "Быстрые заметки")
                note(content, "Только вспомогательные инструменты. Настройки не изменяют Standoff 2.")
            }
            else -> {
                section(content, "ДРУГОЕ")
                note(content, "NOXIS EXTERNAL  •  Версия 1.0")
                note(content, "Плавающую панель можно перемещать за верхнюю строку.")
            }
        }
    }

    private fun buildAim(parent: LinearLayout) {
        section(parent, "SILENT AIM")
        note(parent, "Только выбор зон для самостоятельной тренировки — без наведения на игроков.")
        choice(parent, listOf("Head", "Neck", "Body", "Pelvis", "Legs"), selectedZone) {
            selectedZone = it
        }
        section(parent, "ТРАЕКТОРИЯ AIM")
        choice(parent, listOf("360", "Экран", "Круг"), selectedTrajectory) {
            selectedTrajectory = it
        }
        note(parent, "Выбор задаёт отображение тренировочной разметки, не управляет прицелом в игре.")
    }

    private fun section(parent: LinearLayout, text: String) {
        parent.addView(label(text, 10f, orange, true).apply {
            setPadding(2, 10, 2, 7)
        })
    }

    private fun note(parent: LinearLayout, text: String) {
        parent.addView(label(text, 10f, Color.LTGRAY, false).apply {
            setPadding(2, 2, 2, 7)
        })
    }

    private fun choice(
        parent: LinearLayout,
        options: List<String>,
        selected: String,
        onSelect: (String) -> Unit = {}
    ) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        options.forEach { option ->
            val active = option == selected
            val item = label(option, 10f, if (active) Color.BLACK else Color.WHITE, true).apply {
                gravity = Gravity.CENTER
                background = rounded(if (active) orange else card, 9)
                setPadding(7, 10, 7, 10)
                setOnClickListener {
                    onSelect(option)
                    refreshContent()
                }
            }
            val lp = LinearLayout.LayoutParams(0, -2, 1f)
            lp.setMargins(2, 2, 2, 2)
            row.addView(item, lp)
        }
        parent.addView(row)
    }

    private fun toggle(parent: LinearLayout, title: String) {
        var enabled = false
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(card, 9)
            setPadding(10, 8, 10, 8)
        }
        row.addView(label(title, 11f, Color.WHITE, false),
            LinearLayout.LayoutParams(0, -2, 1f))
        val state = label("ВЫКЛ", 10f, orange, true)
        row.addView(state)
        row.setOnClickListener {
            enabled = !enabled
            state.text = if (enabled) "ВКЛ" else "ВЫКЛ"
            Toast.makeText(this, "$title: ${if (enabled) "вкл" else "выкл"}", Toast.LENGTH_SHORT).show()
        }
        val lp = LinearLayout.LayoutParams(-1, -2)
        lp.setMargins(0, 3, 0, 3)
        parent.addView(row, lp)
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean): TextView =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
        }

    override fun onDestroy() {
        if (panel != null) {
            runCatching { wm.removeView(panel) }
            panel = null
        }
        super.onDestroy()
    }
}
