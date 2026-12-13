package com.callwave.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.telephony.PhoneStateListener
import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.view.View
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {
    private lateinit var callStatus: TextView
    private lateinit var simStatus: TextView
    private lateinit var routeStatus: TextView
    private lateinit var rootStatus: TextView
    private lateinit var selectedAudio: TextView
    private lateinit var simSpinner: Spinner
    private lateinit var playButton: Button
    private lateinit var pauseButton: Button
    private lateinit var stopButton: Button
    private val prefs by lazy { getSharedPreferences("callwave", Context.MODE_PRIVATE) }
    private val listeners = mutableListOf<Pair<TelephonyManager, PhoneStateListener>>()
    private val subscriptions = mutableListOf<SubscriptionInfo>()
    private var selectedSubscriptionId: Int = SubscriptionManager.INVALID_SUBSCRIPTION_ID
    private var audioUri: Uri? = null

    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            audioUri = uri
            val name = displayName(uri)
            prefs.edit().putString("audio_uri", uri.toString()).putString("audio_name", name).apply()
            selectedAudio.text = name
        }
    }
    private val permissionRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) loadSubscriptionsAndMonitor() else callStatus.text = "CALL STATE\nPhone permission denied."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = 0xFF0B0D12.toInt()
        window.navigationBarColor = 0xFF0B0D12.toInt()
        buildUi()
        prefs.getString("audio_uri", null)?.let { audioUri = Uri.parse(it) }
        selectedAudio.text = prefs.getString("audio_name", "No audio selected")
        if (checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) loadSubscriptionsAndMonitor()
        else permissionRequest.launch(Manifest.permission.READ_PHONE_STATE)
    }

    override fun onResume() { super.onResume(); if (checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) loadSubscriptionsAndMonitor() }
    override fun onPause() { stopMonitoring(); super.onPause() }

    private fun buildUi() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(24), dp(20), dp(20)); setBackgroundColor(0xFF0B0D12.toInt()) }
        val scroll = ScrollView(this)
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(label("CALLWAVE  /  0.3.1", 12, 0xFFAA9FFF.toInt(), true))
        body.addView(label("Call audio studio", 29, Color.WHITE, true).apply { setPadding(0, dp(8), 0, dp(4)) })
        body.addView(label("Galaxy A52 · Magisk Alpha research build", 14, 0xFF9BA3B4.toInt(), false))

        callStatus = card("CALL STATE", "Waiting for phone permission…")
        body.addView(callStatus, lp(top=22,bottom=10))
        simStatus = card("SIM MONITORING", "Loading subscriptions…")
        body.addView(simStatus, lp(bottom=10))
        routeStatus = card("QUALCOMM UPLINK", "Not inspected")
        body.addView(routeStatus, lp(bottom=10))
        rootStatus = card("MAGISK ROOT", "Not checked")
        body.addView(rootStatus, lp(bottom=8))
        body.addView(button("Check Magisk root access") { checkRootAccess() }, lp(bottom=14))

        body.addView(label("TARGET SIM", 11, 0xFF9BA3B4.toInt(), true).apply { setPadding(0, dp(4), 0, dp(6)) })
        simSpinner = Spinner(this)
        body.addView(simSpinner, lp(bottom=14))
        simSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedSubscriptionId = if (position == 0) SubscriptionManager.INVALID_SUBSCRIPTION_ID else subscriptions.getOrNull(position - 1)?.subscriptionId ?: SubscriptionManager.INVALID_SUBSCRIPTION_ID
                prefs.edit().putInt("selected_sub_id", selectedSubscriptionId).apply()
                if (checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) startMonitoring()
            }
        }

        val audioPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(15), dp(15), dp(15), dp(15)); setBackgroundColor(0xFF171C26.toInt()) }
        audioPanel.addView(label("GREETING AUDIO", 11, 0xFF9BA3B4.toInt(), true))
        selectedAudio = label("No audio selected", 16, Color.WHITE, true).apply { setPadding(0, dp(10), 0, dp(12)) }
        audioPanel.addView(selectedAudio)
        audioPanel.addView(button("Choose WAV / MP3 / M4A") { picker.launch(arrayOf("audio/*")) })
        body.addView(audioPanel, lp(bottom=14))

        body.addView(button("Inspect telephony output") { inspectRoute() }, lp(bottom=12))
        playButton = button("Play greeting into cellular call", enabled=false) { }
        pauseButton = button("Pause", enabled=false) { }
        stopButton = button("Stop", enabled=false) { }
        body.addView(playButton, lp(bottom=8)); body.addView(pauseButton, lp(bottom=8)); body.addView(stopButton, lp(bottom=12))
        body.addView(label("MICROPHONE MODE: REPLACE", 13, 0xFFAA9FFF.toInt(), true))
        body.addView(label("Selected behavior: when the native uplink engine is implemented, the greeting will replace the live microphone while playing. The physical microphone must be restored when playback stops.", 13, 0xFFB8BECA.toInt(), false).apply { setPadding(0, dp(6), 0, dp(10)) })
        body.addView(label("UPLINK ENGINE NOT YET AVAILABLE", 13, 0xFFFFC66D.toInt(), true))
        body.addView(label("This build provides SIM selection, call-state monitoring and audio-file selection. The Qualcomm IN-CALL-MUSIC output is vendor-specific; the native HAL playback engine has not yet been validated or implemented. Playback controls remain disabled so audio is not accidentally sent to the loudspeaker or misrepresented as caller-side audio.", 13, 0xFFB8BECA.toInt(), false).apply { setPadding(0, dp(8), 0, dp(12)) })
        body.addView(label("MAGISK INTEGRATION", 15, Color.WHITE, true).apply { setPadding(0, dp(8), 0, dp(6)) })
        body.addView(label("This build can request and verify a Magisk su grant. It does not install a Magisk module or change audio routing. A device-specific native HAL service and SELinux validation are still required.", 13, 0xFF9BA3B4.toInt(), false))
        scroll.addView(body); root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f)); setContentView(root)
    }

    private fun loadSubscriptionsAndMonitor() {
        try {
            val sm = getSystemService(SubscriptionManager::class.java)
            subscriptions.clear(); subscriptions.addAll(sm.activeSubscriptionInfoList.orEmpty().sortedBy { it.simSlotIndex })
            val labels = mutableListOf("Automatic · monitor all active SIMs")
            subscriptions.forEach { info -> labels.add("SIM ${info.simSlotIndex + 1} · ${info.displayName ?: "Subscription"}") }
            simSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
            val saved = prefs.getInt("selected_sub_id", SubscriptionManager.INVALID_SUBSCRIPTION_ID)
            selectedSubscriptionId = saved
            val index = if (saved == SubscriptionManager.INVALID_SUBSCRIPTION_ID) 0 else subscriptions.indexOfFirst { it.subscriptionId == saved }.let { if (it < 0) 0 else it + 1 }
            simSpinner.setSelection(index, false)
            startMonitoring()
        } catch (e: Exception) { simStatus.text = "SIM MONITORING\n${e.javaClass.simpleName}: ${e.message ?: "unavailable"}" }
    }

    @Suppress("DEPRECATION")
    private fun startMonitoring() {
        stopMonitoring()
        try {
            val base = getSystemService(TelephonyManager::class.java)
            val targets = if (selectedSubscriptionId == SubscriptionManager.INVALID_SUBSCRIPTION_ID) subscriptions else subscriptions.filter { it.subscriptionId == selectedSubscriptionId }
            if (targets.isEmpty()) register(base, "Default subscription") else targets.forEach { info ->
                val tm = base.createForSubscriptionId(info.subscriptionId)
                register(tm, "SIM ${info.simSlotIndex + 1}")
            }
            simStatus.text = "SIM MONITORING\nMonitoring ${listeners.size} subscription(s) while CallWave is open."
        } catch (e: Exception) { callStatus.text = "CALL STATE\nMonitoring unavailable: ${e.message}" }
    }

    @Suppress("DEPRECATION")
    private fun register(tm: TelephonyManager, label: String) {
        val l = object : PhoneStateListener() {
            override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                val stateText = when (state) { TelephonyManager.CALL_STATE_IDLE -> "Idle"; TelephonyManager.CALL_STATE_RINGING -> "Ringing"; else -> "Off-hook / active or dialing" }
                callStatus.text = "CALL STATE\n$label: $stateText"
            }
        }
        tm.listen(l, PhoneStateListener.LISTEN_CALL_STATE)
        listeners += tm to l
    }

    @Suppress("DEPRECATION")
    private fun stopMonitoring() { listeners.forEach { (tm, l) -> try { tm.listen(l, PhoneStateListener.LISTEN_NONE) } catch (_: Exception) {} }; listeners.clear() }


    private fun checkRootAccess() {
        rootStatus.text = "MAGISK ROOT\nChecking root authorization…"
        Thread {
            val result = try {
                val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "id; command -v magisk"))
                val output = process.inputStream.bufferedReader().readText().trim()
                val error = process.errorStream.bufferedReader().readText().trim()
                val code = process.waitFor()
                if (code == 0 && output.contains("uid=0")) "Root granted\n$output"
                else "Root not granted\n${if (error.isNotBlank()) error else output}"
            } catch (e: Exception) { "Root check failed\n${e.javaClass.simpleName}: ${e.message}" }
            runOnUiThread { rootStatus.text = "MAGISK ROOT\n$result" }
        }.start()
    }

    private fun inspectRoute() {
        val am = getSystemService(android.media.AudioManager::class.java)
        val device = am.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.type == android.media.AudioDeviceInfo.TYPE_TELEPHONY }
        routeStatus.text = if (device != null) "QUALCOMM UPLINK\nTelephony output device is exposed. This does not prove the privileged in-call music stream can be opened." else "QUALCOMM UPLINK\nNo telephony output device exposed to this app. Vendor integration is still required."
    }

    private fun displayName(uri: Uri): String = contentResolver.query(uri, null, null, null, null)?.use { c -> val i=c.getColumnIndex(OpenableColumns.DISPLAY_NAME); if (i>=0 && c.moveToFirst()) c.getString(i) else "Selected audio" } ?: "Selected audio"
    private fun card(title: String, value: String) = label("$title\n$value", 14, Color.WHITE, true).apply { setPadding(dp(14), dp(14), dp(14), dp(14)); setBackgroundColor(0xFF171C26.toInt()) }
    private fun button(title: String, enabled: Boolean = true, action: () -> Unit) = Button(this).apply { text=title; isAllCaps=false; isEnabled=enabled; setTextColor(Color.WHITE); setBackgroundColor(if(enabled) 0xFF6555D9.toInt() else 0xFF343846.toInt()); setOnClickListener { action() } }
    private fun label(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply { text=value; textSize=size.toFloat(); setTextColor(color); if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD) }
    private fun lp(bottom: Int=0, top: Int=0) = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin=dp(bottom); topMargin=dp(top) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
