package com.blisko.app.util

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class VoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var file: File? = null
    private var startedAt = 0L

    fun elapsedMs(): Long = if (startedAt > 0L) System.currentTimeMillis() - startedAt else 0L

    fun start(): Boolean {
        cancel()
        val sources = intArrayOf(
            MediaRecorder.AudioSource.MIC,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.DEFAULT,
        )
        for (source in sources) {
            val out = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
            val r = runCatching {
                val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
                rec.setAudioSource(source)
                rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                rec.setAudioChannels(1)
                rec.setAudioEncodingBitRate(64000)
                rec.setAudioSamplingRate(44100)
                rec.setOutputFile(out.absolutePath)
                rec.prepare()
                rec.start()
                rec
            }.getOrNull()
            if (r != null) {
                recorder = r
                file = out
                startedAt = System.currentTimeMillis()
                return true
            }
            runCatching { out.delete() }
        }
        return false
    }

    fun stop(): Pair<File, Long>? {
        val r = recorder ?: return null
        val f = file
        val dur = elapsedMs()
        recorder = null
        file = null
        startedAt = 0L
        val ok = runCatching {
            r.stop()
            r.release()
            true
        }.getOrElse {
            runCatching { r.release() }
            false
        }
        return if (ok && f != null && f.exists() && f.length() > 0) f to dur else {
            runCatching { f?.delete() }
            null
        }
    }

    fun cancel() {
        val r = recorder
        val f = file
        recorder = null
        file = null
        startedAt = 0L
        if (r != null) {
            runCatching { r.stop() }
            runCatching { r.release() }
        }
        runCatching { f?.delete() }
    }
}
