package com.example.audio_enhancers

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlin.concurrent.thread
import android.os.Process

class AudioRecordManager(
    private val sampleRate: Int = 16000
) {

    private val channelConfig =
        AudioFormat.CHANNEL_IN_MONO

    private val audioFormat =
        AudioFormat.ENCODING_PCM_16BIT

    private val minBuffer =
        AudioRecord.getMinBufferSize(
            sampleRate,
            channelConfig,
            audioFormat
        )

    private var record: AudioRecord? = null

    private var running = false

    fun start(
        onData: (ShortArray, Int) -> Unit
    ) {

        if (running) return

        record = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            sampleRate,
            channelConfig,
            audioFormat,
            minBuffer
        )

        record?.let { r ->

            running = true

            r.startRecording()

            thread(start = true) {

                // increase thread priority for audio processing
                try {
                    Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
                } catch (_: Exception) {
                }

                // choose read buffer in samples: at least 256 or half of minBuffer (minBuffer in bytes)
                val readSamples = Math.max(256, minBuffer / 2)
                val buffer = ShortArray(readSamples)

                while (running) {

                    val read =
                        r.read(
                            buffer,
                            0,
                            buffer.size
                        )

                    if (read > 0) {
                        onData(buffer, read)
                    }
                }
            }
        }
    }

    fun stop() {

        running = false

        record?.let {

            try {
                it.stop()
            } catch (_: Exception) {
            }

            it.release()
        }

        record = null
    }
}