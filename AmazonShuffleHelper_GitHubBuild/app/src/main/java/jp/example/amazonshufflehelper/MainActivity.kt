package jp.example.amazonshufflehelper

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var toggle: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 28, 28, 28)
        }
        status = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.CENTER
            text = "Amazon Musicを再生してから開始してください"
        }
        toggle = Button(this).apply {
            textSize = 20f
            text = "開始"
            setOnClickListener { toggleAutomation() }
        }
        val permission = Button(this).apply {
            text = "通知アクセスを設定"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        }
        layout.addView(status)
        layout.addView(toggle)
        layout.addView(permission)
        setContentView(layout)
        refresh()
    }

    private fun toggleAutomation() {
        val prefs = getSharedPreferences("helper", MODE_PRIVATE)
        if (prefs.getBoolean("running", false)) {
            prefs.edit().putBoolean("running", false).apply()
            MusicAccessService.requestRefresh(this)
        } else {
            if (!MusicAccessService.hasAccess(this)) {
                status.text = "先に「通知アクセスを設定」から許可してください"
                return
            }
            prefs.edit().putBoolean("running", true).apply()
            MusicAccessService.requestRefresh(this)
        }
        refresh()
    }

    private fun refresh() {
        val running = getSharedPreferences("helper", MODE_PRIVATE).getBoolean("running", false)
        toggle.text = if (running) "停止" else "開始"
        status.text = if (running) "自動選曲中（試作版）" else "Amazon Musicを再生してから開始してください"
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }
}
