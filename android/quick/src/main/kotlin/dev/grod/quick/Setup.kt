package dev.grod.quick

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch

val Context.prefs get() = getSharedPreferences("quick", Context.MODE_PRIVATE)
fun Context.dp(n: Int) = (n * resources.displayMetrics.density).toInt()

class Setup : Activity() {
    private val ui by lazy { Ui(this) }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.setBackgroundDrawable(ui.box(R.color.grod_background, null, 0))
    }

    override fun onResume() {
        super.onResume()
        val body = ui.column().apply { setPadding(dp(20), dp(40), dp(20), dp(32)) }
        fun add(v: View) = body.addView(v, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        add(ui.text("Grod Quick", 24f, bold = true))
        add(ui.muted("Aramak için sağdaki çizgiye dokun. Uygulamayı açmak için simgesine sürükle ve bırak. Pano için yukarı kaydır.", 16f))
        val service = Intent(this, Edge::class.java)
        if (!Settings.canDrawOverlays(this)) {
            add(ui.text("Kenar çizgisi için diğer uygulamaların üzerinde gösterme izni gerekiyor."))
            add(ui.button("İzin ayarlarını aç", Ui.Kind.PRIMARY) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            })
        } else {
            add(ui.button("Kenar çizgisini aç", Ui.Kind.PRIMARY) {
                startForegroundService(service)
                finish()
            })
            add(ui.button("Kenar çizgisini kapat") {
                stopService(service)
                finish()
            })
        }
        val history = ui.section(body, "Pano geçmişi")
        val toggle = Switch(this).apply {
            contentDescription = "Son metni kaydet"
            thumbTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(ui.color(R.color.grod_accent), ui.color(R.color.grod_muted_foreground))
            )
            isChecked = prefs.getBoolean("capture", false)
            setOnCheckedChangeListener { _, enabled -> prefs.edit().putBoolean("capture", enabled).apply() }
        }
        ui.row(history, "Son metni kaydet", "Yalnızca Pano sekmesi açıldığında", toggle)
        add(ui.muted("Son 50 metin cihazda kalır. Hassas olarak işaretlenmeyen şifreler de kaydedilebilir. Sabitlemek veya silmek için metne basılı tut.").apply {
            setPadding(0, dp(12), 0, 0)
        })
        add(ui.button("Tüm geçmişi sil") {
            ui.dialog("Pano geçmişi silinsin mi?", "Sabitlenenler dahil tüm kayıtlar silinecek.",
                buttons = listOf("Vazgeç" to {}, "Sil" to { prefs.edit().remove("clips").apply() }))
        })
        setContentView(ScrollView(this).apply { addView(body) })
    }
}
