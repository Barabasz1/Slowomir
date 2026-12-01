package com.zpi.slowomir.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Base64
import android.util.Log
import com.zpi.slowomir.voice.stt.VoiceInput
import com.zpi.slowomir.voice.stt.VoiceInputSink
import com.zpi.slowomir.voice.stt.VoiceStateSource
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import org.json.JSONObject

/**
 * Debug-only bridge for `tools/adb_tui`. Registered in the debug manifest, so release builds don't contain it.
 *
 * Inject input (text is base64 UTF-8 so Polish characters survive the adb shell):
 *   adb shell am broadcast -n com.zpi.slowomir/com.zpi.slowomir.debug.AdbDebugReceiver \
 *       -a com.zpi.slowomir.debug.INPUT --es kind final --es b64 <base64>
 * kind = final | partial | wake | kws | stt
 *
 * Read state (returned as the broadcast result, printed by `am` as `data="{...}"`):
 *   adb shell am broadcast -n ... -a com.zpi.slowomir.debug.STATE
 */
class AdbDebugReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Deps {
        fun sink(): VoiceInputSink
        fun stateSource(): VoiceStateSource
    }

    override fun onReceive(context: Context, intent: Intent) {
        val deps = EntryPointAccessors.fromApplication(context.applicationContext, Deps::class.java)
        val reply = JSONObject()

        when (intent.action) {
            ACTION_INPUT -> {
                val kind = intent.getStringExtra("kind") ?: "final"
                val text = intent.getStringExtra("b64")
                    ?.let { String(Base64.decode(it, Base64.DEFAULT), Charsets.UTF_8) }
                    ?: intent.getStringExtra("text").orEmpty()

                val input: VoiceInput? = when (kind) {
                    "final" -> VoiceInput.SpeechFinal(text)
                    "partial" -> VoiceInput.SpeechPartial(text)
                    "wake" -> VoiceInput.KeywordDetected
                    "kws" -> VoiceInput.EnableKwsMode
                    "stt" -> VoiceInput.EnableSpeechRecognition
                    else -> null
                }
                if (input == null) {
                    reply.put("ok", false).put("error", "unknown kind '$kind'")
                } else {
                    Log.i(TAG, "Injecting $input")
                    deps.sink().accept(input)
                    reply.put("ok", true).put("sent", input.toString())
                }
            }

            ACTION_STATE -> reply.put("ok", true)

            else -> reply.put("ok", false).put("error", "unknown action ${intent.action}")
        }

        val state = deps.stateSource().state.value
        reply.put("state", state::class.java.simpleName)
        reply.put("detail", state.toString())
        setResultData(reply.toString())
    }

    companion object {
        private const val TAG = "AdbDebug"
        const val ACTION_INPUT = "com.zpi.slowomir.debug.INPUT"
        const val ACTION_STATE = "com.zpi.slowomir.debug.STATE"
    }
}
