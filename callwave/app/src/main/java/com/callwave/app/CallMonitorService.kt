package com.callwave.app

import android.net.Uri
import android.telecom.Call
import android.telecom.InCallService

class CallMonitorService : InCallService() {
    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        call.registerCallback(callback)
        update(call.state)
    }
    override fun onCallRemoved(call: Call) {
        call.unregisterCallback(callback)
        update(Call.STATE_DISCONNECTED)
        CallAudioPlayer.stop()
        super.onCallRemoved(call)
    }
    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) = update(state)
    }
    private fun update(state: Int) { callActive = state == Call.STATE_ACTIVE }
    companion object { @Volatile var callActive: Boolean = false }
}
