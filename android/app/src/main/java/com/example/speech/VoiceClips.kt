package com.example.speech

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer

/** Plays Tara's recorded lines from assets/voice. The recordings are made by voice/record.mjs. */
class VoiceClips(private val context: Context) {
    private val names: Set<String> by lazy {
        runCatching { context.assets.list("voice")?.toSet() }.getOrNull().orEmpty()
    }
    private var player: MediaPlayer? = null

    fun has(text: String): Boolean = "${clipId(text)}.mp3" in names

    /** Returns false if there is no recording or it cannot be played, so the phone's own voice can be used. */
    fun play(text: String, onDone: () -> Unit): Boolean {
        stop()
        if (!has(text)) return false
        val p = MediaPlayer()
        return runCatching {
            p.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            context.assets.openFd("voice/${clipId(text)}.mp3").use { p.setDataSource(it) }
            p.setOnCompletionListener { finish(it, onDone) }
            p.setOnErrorListener { mp, _, _ -> finish(mp, onDone); true }
            p.prepare()
            p.start()
            player = p
        }.onFailure { p.release() }.isSuccess
    }

    fun stop() {
        player?.let { p -> runCatching { p.stop() }; p.release() }
        player = null
    }

    private fun finish(p: MediaPlayer, onDone: () -> Unit) {
        if (player !== p) return
        player = null
        p.release()
        onDone()
    }

    companion object {
        /** The recording's file name for a line. Must match clipId in web/convex/say.ts. */
        fun clipId(text: String): String {
            var a = 0xdeadbeef.toInt()
            var b = 0x41c6ce57
            for (c in text) {
                a = (a xor c.code) * 2654435761L.toInt()
                b = (b xor c.code) * 1597334677
            }
            a = ((a xor (a ushr 16)) * 2246822507L.toInt()) xor ((b xor (b ushr 13)) * 3266489909L.toInt())
            b = ((b xor (b ushr 16)) * 2246822507L.toInt()) xor ((a xor (a ushr 13)) * 3266489909L.toInt())
            return (4294967296L * (2097151 and b) + (a.toLong() and 0xffffffffL)).toString(36)
        }
    }
}
