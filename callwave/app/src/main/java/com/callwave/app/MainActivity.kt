package com.callwave.app

import android.Manifest
import androidx.activity.ComponentActivity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity

class MainActivity : ComponentActivity() {
    private lateinit var status: TextView
    private lateinit var selected: TextView
    private val prefs by lazy { getSharedPreferences("callwave", Context.MODE_PRIVATE) }
    private val pickAudio = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            prefs.edit().putString("audio_uri", uri.toString()).putString("audio_name", displayName(uri)).apply()
            refreshSelection()
        }
    }
    private val requestNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(11,13,18)
        window.navigationBarColor = Color.rgb(11,13,18)
        buildUi()
        refreshSelection()
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(28), dp(22), dp(20)); setBackgroundColor(Color.rgb(11,13,18)) }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val brand = text("CALLWAVE", 13, 0xFF9B8CFF.toInt(), true)
        content.addView(brand)
        content.addView(text("Call audio player", 29, Color.WHITE, true).apply { setPadding(0, dp(8), 0, dp(4)) })
        content.addView(text("Play a selected greeting into a supported cellular-call audio route.", 14, 0xFF9BA3B4.toInt(), false))
        status = text("Checking call-audio route…", 14, Color.WHITE, true).apply { setPadding(dp(14), dp(14), dp(14), dp(14)); setBackgroundColor(0xFF171C26.toInt()) }
        content.addView(status, margin(top=22,bottom=14))
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(16)); setBackgroundColor(0xFF171C26.toInt()) }
        panel.addView(text("SELECTED GREETING", 11, 0xFF9BA3B4.toInt(), true))
        selected = text("No audio selected", 17, Color.WHITE, true).apply { setPadding(0, dp(10), 0, dp(12)) }
        panel.addView(selected)
        panel.addView(button("Choose WAV / MP3 / M4A") { pickAudio.launch(arrayOf("audio/*")) })
        content.addView(panel, margin(bottom=14))
        content.addView(button("Test audio route") { testRoute() }, margin(bottom=10))
        content.addView(button("Play greeting during active call") { startPlayback() }, margin(bottom=10))
        content.addView(button("Stop playback", secondary=true) { CallAudioPlayer.stop(); toast("Playback stopped") }, margin(bottom=18))
        content.addView(text("Important", 15, Color.WHITE, true))
        content.addView(text("This is an experimental rooted system-app build. A successful route check does not prove that Samsung's modem uplink accepts audio. Test with a consenting second phone before relying on it. If the route is unavailable, the app will report that rather than play through your loudspeaker.", 13, 0xFF9BA3B4.toInt(), false).apply { setPadding(0, dp(8), 0, 0) })
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun testRoute() {
        val devices = getSystemService(android.media.AudioManager::class.java).getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS)
        val telephony = devices.firstOrNull { it.type == android.media.AudioDeviceInfo.TYPE_TELEPHONY }
        status.text = if (telephony != null) "Telephony output is exposed. This is promising, not proof of uplink delivery." else "No TYPE_TELEPHONY output is exposed to this app. Direct injection is unlikely with this route."
    }

    private fun startPlayback() {
        val uri = prefs.getString("audio_uri", null)?.let(Uri::parse)
        if (uri == null) { toast("Choose an audio file first"); return }
        if (!CallMonitorService.callActive) { toast("No active cellular call detected"); return }
        val ok = CallAudioPlayer.play(this, uri)
        toast(if (ok) "Playback started; verify from the other phone" else "Could not open telephony audio route")
    }

    private fun refreshSelection() { selected.text = prefs.getString("audio_name", "No audio selected") ?: "No audio selected" }
    private fun displayName(uri: Uri): String = contentResolver.query(uri, null, null, null, null)?.use { c ->
        val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME); if (i >= 0 && c.moveToFirst()) c.getString(i) else "Selected audio"
    } ?: "Selected audio"
    private fun button(label: String, secondary: Boolean = false, action: () -> Unit) = Button(this).apply {
        text = label; isAllCaps = false; textSize = 14f; setTextColor(Color.WHITE)
        setBackgroundColor(if (secondary) 0xFF252B38.toInt() else 0xFF6555D9.toInt())
        setOnClickListener { action() }
    }
    private fun text(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply { text=value; textSize=size.toFloat(); setTextColor(color); if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD) }
    private fun margin(bottom: Int = 0, top: Int = 0) = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin=dp(bottom); topMargin=dp(top) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
