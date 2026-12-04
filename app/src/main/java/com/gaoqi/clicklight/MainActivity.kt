package com.gaoqi.clicklight

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.*

class MainActivity : Activity() {

    private lateinit var switch: SwitchView
    private lateinit var status: TextView
    private lateinit var sound: ClickSound
    private lateinit var cam: CameraManager
    private var torchId: String? = null
    private val prefs by lazy { getSharedPreferences("s", Context.MODE_PRIVATE) }

    private var flashFollow: Boolean
        get() = prefs.getBoolean("flash", true); set(v) { prefs.edit().putBoolean("flash", v).apply() }
    private var soundOn: Boolean
        get() = prefs.getBoolean("sound", true); set(v) { prefs.edit().putBoolean("sound", v).apply() }
    private var themeIdx: Int
        get() = prefs.getInt("theme", 0); set(v) { prefs.edit().putInt("theme", v).apply() }
    private lateinit var gear: TextView
    private var hapticOn: Boolean
        get() = prefs.getBoolean("haptic", true); set(v) { prefs.edit().putBoolean("haptic", v).apply() }

    private val dp get() = resources.displayMetrics.density

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        sound = ClickSound(this)
        cam = getSystemService(CameraManager::class.java)
        torchId = cam.cameraIdList.firstOrNull {
            cam.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }

        val root = FrameLayout(this).apply { setBackgroundColor(Color.parseColor("#F4F3F0")) }

        switch = SwitchView(this)
        root.addView(switch, FrameLayout.LayoutParams(-1, -1))

        status = TextView(this).apply {
            setTextColor(Color.parseColor("#B5B1AA")); textSize = 12f; letterSpacing = 0.35f
            gravity = Gravity.CENTER
        }
        root.addView(status, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply { bottomMargin = (64 * dp).toInt() })

        gear = TextView(this).apply {
            text = "⚙"; textSize = 20f; setTextColor(Color.parseColor("#BDB9B2"))
            gravity = Gravity.CENTER
            setOnClickListener { showSettings() }
        }
        root.addView(gear, FrameLayout.LayoutParams((56 * dp).toInt(), (56 * dp).toInt(), Gravity.TOP or Gravity.END).apply {
            topMargin = (36 * dp).toInt(); rightMargin = (12 * dp).toInt()
        })

        setContentView(root)

        switch.onToggle = { on -> onToggled(on) }
        applyTheme()
        updateStatus()
    }

    private fun onToggled(on: Boolean) {
        if (soundOn) sound.play(on)
        if (hapticOn) vibrate(on)
        if (flashFollow) setTorch(on)
        updateStatus()
    }

    private fun vibrate(on: Boolean) {
        val v = getSystemService(Vibrator::class.java)
        if (v != null && v.hasVibrator()) {
            // a firm "thunk" then a small rebound, like a rocker hitting its stop.
            // Long enough that the system doesn't swap it for its faint built-in tap effect.
            val effect = if (on) VibrationEffect.createWaveform(longArrayOf(0, 45, 30, 22), intArrayOf(0, 255, 0, 170), -1)
                         else VibrationEffect.createWaveform(longArrayOf(0, 40, 30, 18), intArrayOf(0, 230, 0, 140), -1)
            val attrs = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            @Suppress("DEPRECATION") v.vibrate(effect, attrs)
        } else switch.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    private fun setTorch(on: Boolean) {
        val id = torchId ?: return
        try { cam.setTorchMode(id, on) } catch (_: Exception) {
            Toast.makeText(this, "闪光灯被占用", Toast.LENGTH_SHORT).show()
        }
    }

    private fun applyTheme() {
        val th = Theme.get(themeIdx)
        switch.theme = th
        status.setTextColor(th.text); gear.setTextColor(th.text)
        var f = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        if (!th.dark) f = f or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        window.decorView.systemUiVisibility = f
        window.decorView.setBackgroundColor(th.bg)
    }

    private fun updateStatus() {
        val s = if (switch.isOn) "开" else "关"
        val f = when {
            torchId == null -> "  ·  无闪光灯"
            flashFollow -> "  ·  灯光跟随"
            else -> "  ·  灯光关闭"
        }
        status.text = s + f
    }

    override fun onStop() {
        super.onStop()
        // don't leave the torch burning when the app is not visible
        if (switch.isOn && flashFollow) setTorch(false)
    }

    override fun onStart() {
        super.onStart()
        if (::switch.isInitialized && switch.isOn && flashFollow) setTorch(true)
    }

    override fun onDestroy() { sound.release(); super.onDestroy() }

    private fun showSettings() {
        val dlg = Dialog(this)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (24 * dp).toInt(); setPadding(pad, pad, pad, (12 * dp).toInt())
            background = GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = 24 * dp }
        }
        box.addView(TextView(this).apply {
            text = "设置"; textSize = 18f; setTextColor(Color.parseColor("#2B2A28"))
            setPadding(0, 0, 0, (12 * dp).toInt())
        })
        fun row(label: String, sub: String, value: Boolean, set: (Boolean) -> Unit) {
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(0, (10 * dp).toInt(), 0, (10 * dp).toInt()) }
            val t = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            t.addView(TextView(this).apply { text = label; textSize = 16f; setTextColor(Color.parseColor("#2B2A28")) })
            t.addView(TextView(this).apply { text = sub; textSize = 12f; setTextColor(Color.parseColor("#9A968F")) })
            r.addView(t, LinearLayout.LayoutParams(0, -2, 1f))
            r.addView(Switch(this).apply { isChecked = value; setOnCheckedChangeListener { _, c -> set(c) } })
            box.addView(r)
        }
        row("闪光灯跟随开关", if (torchId == null) "此设备没有闪光灯" else "关掉就只听声音", flashFollow) { c ->
            flashFollow = c
            setTorch(c && switch.isOn)
            updateStatus()
        }
        row("咔哒声", "开关时的机械声", soundOn) { soundOn = it }
        row("震动反馈", "按下时的手感", hapticOn) { hapticOn = it }
        box.addView(TextView(this).apply { text = "主题"; textSize = 16f; setTextColor(Color.parseColor("#2B2A28"))
            setPadding(0, (14 * dp).toInt(), 0, (10 * dp).toInt()) })
        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val chipViews = mutableListOf<View>()
        fun paintChips() {
            Theme.ALL.forEachIndexed { i, th ->
                chipViews[i].background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL; setColor(th.bg)
                    setStroke(((if (i == themeIdx) 3 else 1) * dp).toInt(), if (i == themeIdx) Color.parseColor("#F0A63A") else Color.parseColor("#DDDAD4"))
                }
            }
        }
        Theme.ALL.forEachIndexed { i, th ->
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
            val v = View(this); chipViews.add(v)
            col.addView(v, LinearLayout.LayoutParams((38 * dp).toInt(), (38 * dp).toInt()))
            col.addView(TextView(this).apply { text = th.name; textSize = 11f; setTextColor(Color.parseColor("#9A968F")); gravity = Gravity.CENTER
                setPadding(0, (4 * dp).toInt(), 0, 0) })
            col.setOnClickListener { themeIdx = i; applyTheme(); paintChips() }
            chips.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        }
        paintChips()
        box.addView(chips, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = (12 * dp).toInt() })
        dlg.setContentView(box)
        dlg.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout((resources.displayMetrics.widthPixels * 0.86).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        dlg.show()
    }
}
