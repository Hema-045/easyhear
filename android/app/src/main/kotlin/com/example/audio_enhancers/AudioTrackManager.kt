package com.example.audio_enhancers

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack

class AudioTrackManager(
    private val sampleRate: Int = 16000
) {

    private val channelConfig =
        AudioFormat.CHANNEL_OUT_MONO

    private val audioFormat =
        AudioFormat.ENCODING_PCM_16BIT

    private val minBuffer =
        AudioTrack.getMinBufferSize(
            sampleRate,
            channelConfig,
            audioFormat
        )

    private var track: AudioTrack? = null

    fun start() {

        if (track != null) return

        val attrs =
            AudioAttributes.Builder()
                .setUsage(
                    AudioAttributes.USAGE_VOICE_COMMUNICATION
                )
                .setContentType(
                    AudioAttributes.CONTENT_TYPE_SPEECH
                )
                .build()

        val format =
            AudioFormat.Builder()
                .setEncoding(audioFormat)
                .setSampleRate(sampleRate)
                .setChannelMask(channelConfig)
                .build()

        // Use a larger internal buffer to reduce underruns on heavy processing
        val trackBuffer = (minBuffer * 4).coerceAtLeast(minBuffer)

        track = AudioTrack(
            attrs,
            format,
            trackBuffer,
            AudioTrack.MODE_STREAM,
            AudioManager.AUDIO_SESSION_ID_GENERATE
        )

        track?.play()
    }

    fun write(
        buffer: ShortArray,
        length: Int
    ) {

        track?.write(
            buffer,
            0,
            length,
            AudioTrack.WRITE_BLOCKING
        )
    }

    fun stop() {

        track?.let {

            try {
                it.stop()
            } catch (_: Exception) {
            }

            it.release()
        }

        track = null
    }
}