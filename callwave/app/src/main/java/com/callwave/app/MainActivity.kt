package com.callwave.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.telephony.PhoneStateListener
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.provider.OpenableColumns
import android.view.View
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {
    private lateinit var callStatus: TextView
    private lateinit var routeStatus: TextView
    private lateinit var selected: TextView
    private lateinit var simStatus: TextView
    private val prefs by lazy { getSharedPreferences("callwave", Context.MODE_PRIVATE) }
    private val listeners = mutableListOf<Pair<TelephonyManager, PhoneStateListener>>()
    private var activeCall = false

    private val pickAudio = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            prefs.edit().putString("audio_uri", uri.toString()).putString("audio_name", displayName(uri)).apply()
            refreshSelection()
        }
    }
    private val requestPhonePermission = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (hasPhonePermission()) startCallMonitoring() else callStatus.text = "Phone permission is required for call-state detection."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(11, 13, 18)
        window.navigationBarColor = Color.rgb(11, 13, 18)
        buildUi()
        refreshSelection()
        if (!hasPhonePermission()) requestPhonePermission.launch(arrayOf(Manifest.permission.READ_PHONE_STATE))
    }

    override fun onResume() { super.onResume(); if (hasPhonePermission()) startCallMonitoring() }
    override fun onPause() { stopCallMonitoring(); super.onPause() }

    private fun hasPhonePermission() = checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED

    private fun buildUi() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(28), dp(22), dp(20)); setBackgroundColor(0xFF0B0D12.toInt()) }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(text("CALLWAVE  /  0.2.0", 12, 0xFFAA9FFF.toInt(), true))
        content.addView(text("Call audio studio", 29, Color.WHITE, true).apply { setPadding(0, dp(8), 0, dp(4)) })
        content.addView(text("A rooted-device research prototype for Samsung Galaxy A52.", 14, 0xFF9BA3B4.toInt(), false))

        callStatus = statusCard("CALL STATE", "Waiting for phone permission…")
        content.addView(callStatus, margin(top=22,bottom=10))
        simStatus = statusCard("SIM MONITORING", "Not started")
        content.addView(simStatus, margin(bottom=10))
        routeStatus = statusCard("QUALCOMM UPLINK", "Not tested")
        content.addView(routeStatus, margin(bottom=16))

        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(16)); setBackgroundColor(0xFF171C26.toInt()) }
        panel.addView(text("GREETING AUDIO", 11, 0xFF9BA3B4.toInt(), true))
        selected = text("No audio selected", 17, Color.WHITE, true).apply { setPadding(0, dp(10), 0, dp(12)) }
        panel.addView(selected)
        panel.addView(button("Choose WAV / MP3 / M4A") { pickAudio.launch(arrayOf("audio/*")) })
        content.addView(panel, margin(bottom=14))

        content.addView(button("Inspect telephony output") { inspectRoute() }, margin(bottom=10))
        content.addView(button("Play greeting into cellular call", enabled = false) { })
        content.addView(text("Direct uplink playback is not enabled in this build. Your firmware advertises Qualcomm incall_music_uplink, but Android's public MediaPlayer/AudioTrack APIs cannot request the vendor-only AUDIO_OUTPUT_FLAG_INCALL_MUSIC stream. This build deliberately does not play through the loudspeaker or claim that the recipient can hear the file.", 13, 0xFFFFC66D.toInt(), false).apply { setPadding(0, dp(14), 0, dp(8)) })
        content.addView(text("Next engineering step", 15, Color.WHITE, true).apply { setPadding(0, dp(14), 0, dp(6)) })
        content.addView(text("A native privileged HAL integration must open the Qualcomm in-call music usecase. That requires device-specific validation; root alone does not grant the app access to the vendor HAL or bypass SELinux.", 13, 0xFF9BA3B4.toInt(), false))
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun startCallMonitoring() {
        stopCallMonitoring()
        try {
            val sm = getSystemService(SubscriptionManager::class.java)
            val subs = sm.activeSubscriptionInfoList.orEmpty()
            if (subs.isEmpty()) {
                registerTelephony(getSystemService(TelephonyManager::class.java), "Default subscription")
            } else {
                subs.forEach { info ->
                    val label = info.displayName?.toString()?.takeIf { it.isNotBlank() } ?: "SIM ${info.simSlotIndex + 1}"
                    registerTelephony(getSystemService(TelephonyManager::class.java).createForSubscriptionId(info.subscriptionId), label)
                }
            }
            simStatus.text = "SIM MONITORING\nMonitoring ${listeners.size} subscription(s) while CallWave is open."
        } catch (e: SecurityException) {
            callStatus.text = "Phone permission denied: ${e.message ?: "access unavailable"}"
        } catch (e: Exception) {
            callStatus.text = "Call monitoring unavailable: ${e.javaClass.simpleName}"
        }
    }

    @Suppress("DEPRECATION")
    private fun registerTelephony(tm: TelephonyManager, label: String) {
        val listener = object : PhoneStateListener() {
            override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                val active = state == TelephonyManager.CALL_STATE_OFFHOOK
                activeCall = activeCall || active
                callStatus.text = "CALL STATE\n$label: ${when (state) { TelephonyManager.CALL_STATE_IDLE -> "Idle"; TelephonyManager.CALL_STATE_RINGING -> "Ringing"; else -> "Off-hook / active or dialing" }}"
            }
        }
        tm.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
        listeners += tm to listener
    }

    @Suppress("DEPRECATION")
    private fun stopCallMonitoring() {
        listeners.forEach { (tm, listener) -> try { tm.listen(listener, PhoneStateListener.LISTEN_NONE) } catch (_: Exception) {} }
        listeners.clear()
        activeCall = false
    }

    private fun inspectRoute() {
        val am = getSystemService(android.media.AudioManager::class.java)
        val telephony = am.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.type == android.media.AudioDeviceInfo.TYPE_TELEPHONY }
        routeStatus.text = if (telephony != null) "QUALCOMM UPLINK\nAndroid exposes a telephony output device. This does not confirm that an app can open the vendor in-call music stream or transmit audio." else "QUALCOMM UPLINK\nNo telephony output device exposed to this app. Vendor integration is still required."
    }

    private fun statusCard(label: String, value: String) = text("$label\n$value", 14, Color.WHITE, true).apply { setPadding(dp(14), dp(14), dp(14), dp(14)); setBackgroundColor(0xFF171C26.toInt()) }
    private fun refreshSelection() { selected.text = prefs.getString("audio_name", "No audio selected") ?: "No audio selected" }
    private fun displayName(uri: Uri): String = contentResolver.query(uri, null, null, null, null)?.use { c ->
        val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME); if (i >= 0 && c.moveToFirst()) c.getString(i) else "Selected audio"
    } ?: "Selected audio"
    private fun button(label: String, enabled: Boolean = true, action: () -> Unit) = Button(this).apply {
        text = label; isAllCaps = false; textSize = 14f; isEnabled = enabled; setTextColor(Color.WHITE)
        setBackgroundColor(if (enabled) 0xFF6555D9.toInt() else 0xFF343846.toInt())
        setOnClickListener { action() }
    }
    private fun text(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply { text=value; textSize=size.toFloat(); setTextColor(color); if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD) }
    private fun margin(bottom: Int = 0, top: Int = 0) = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin=dp(bottom); topMargin=dp(top) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
