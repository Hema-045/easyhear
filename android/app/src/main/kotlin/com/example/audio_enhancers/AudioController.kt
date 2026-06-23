package com.example.audio_enhancers

import kotlin.system.measureTimeMillis

class AudioController(
    private val sampleRate: Int = 16000
) {

    companion object {

        // default amplification (soft boost)
        var gain: Float = 1.2f

        // Toggle for enabling noise reduction
        var noiseReduction: Boolean = true

        // Intensity 0.0 - 1.0
        var suppressionIntensity: Double = 0.5

        // Mode: 0=Low,1=Medium,2=High
        var suppressionMode: Int = 1

        // last processing latency in ms (approx)
        @Volatile
        var processingLatencyMs: Long = 0
    }

    private val recorder = AudioRecordManager(sampleRate)

    private val player = AudioTrackManager(sampleRate)

    // Processor does the spectral noise suppression and enhancement (Kotlin fallback)
    private val processor = AudioProcessor(sampleRate)

    // Simple time-domain reducer as fallback
    private val simpleReducer = SimpleNoiseReducer(sampleRate)

    // Noise reduction removed: processing pipeline bypassed

    // simple latency / stats
    @Volatile
    var lastProcessingMs: Long = 0

    private var _lastIntensity: Double = -1.0

    // If heavy processing causes overruns, prefer the lightweight reducer for a few frames
    private var preferSimpleFrames: Int = 0

    fun start() {
        android.util.Log.d("AudioController", "start() called noiseReduction=$noiseReduction")
        player.start()


        recorder.start { buffer, len ->
            android.util.Log.d("AudioController", "recorder callback len=$len")

            // update processor controls
            processor.intensity = suppressionIntensity
            simpleReducer.intensity = suppressionIntensity
            if (_lastIntensity != processor.intensity) {
                android.util.Log.d("AudioController", "intensity changed: ${processor.intensity}")
                _lastIntensity = processor.intensity
            }
            processor.mode = suppressionMode

            var processed: ShortArray
            // Run spectral processor and fallback to simple reducer if needed
            val frameDurationMs = len * 1000L / sampleRate

            val elapsed = measureTimeMillis {
                if (preferSimpleFrames > 0) {
                    processed = simpleReducer.process(buffer, len)
                    preferSimpleFrames -= 1
                } else {
                    processed = processor.process(buffer, len)
                    if (processed.isEmpty()) {
                        processed = simpleReducer.process(buffer, len)
                    }
                }
            }

            // Detect if processing took longer than the audio frame duration -> underrun risk
            if (elapsed > frameDurationMs) {
                android.util.Log.w("AudioController", "processing overrun: elapsed=${elapsed}ms frame=${frameDurationMs}ms; switching to simple reducer for next frames")
                preferSimpleFrames = 4
            }

            lastProcessingMs = elapsed + (processor.fftSize * 1000L / sampleRate)
            processingLatencyMs = lastProcessingMs
            android.util.Log.d("AudioController", "processed=${processed.size} len=$len noiseReduction=active elapsed=$elapsed ms")

            // apply gain and clipping after processing
            for (i in 0 until processed.size) {
                var sample = processed[i].toInt()

                // Amplification
                sample = (sample * gain).toInt()

                if (sample > Short.MAX_VALUE)
                    sample = Short.MAX_VALUE.toInt()

                if (sample < Short.MIN_VALUE)
                    sample = Short.MIN_VALUE.toInt()

                processed[i] = sample.toShort()
            }

            // write processed frames (may be shorter/longer than input)
            player.write(processed, processed.size)
        }
    }

    fun stop() {
        recorder.stop()
        player.stop()
    }
}