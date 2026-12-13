package com.callwave.app

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri

object CallAudioPlayer {
    @Volatile private var player: MediaPlayer? = null

    @Synchronized fun play(context: Context, uri: Uri): Boolean {
        stop()
        val am = context.getSystemService(AudioManager::class.java)
        val telephony = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .firstOrNull { it.type == AudioDeviceInfo.TYPE_TELEPHONY } ?: return false
        return try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build())
                setDataSource(context, uri)
                if (!setPreferredDevice(telephony)) throw IllegalStateException("Telephony route rejected")
                setOnCompletionListener { stop() }
                setOnErrorListener { _, _, _ -> stop(); true }
                prepare()
                start()
            }
            player = mp
            true
        } catch (_: Exception) { stop(); false }
    }

    @Synchronized fun stop() {
        try { player?.stop() } catch (_: Exception) { }
        try { player?.release() } catch (_: Exception) { }
        player = null
    }
}
