package com.example.audio_enhancers

class SimpleNoiseReducer(
    private val sampleRate: Int = 16000
) {
    // running noise floor estimate (RMS)
    private var noiseRms: Double = 1.0

    // smoothing for noise floor (slow)
    private val alpha = 0.999

    // intensity 0.0-1.0 controls aggressiveness
    var intensity: Double = 0.5

    // mode unused for now
    var mode: Int = 1

    fun process(input: ShortArray, length: Int): ShortArray {
        // compute frame RMS
        var sum = 0.0
        for (i in 0 until length) {
            val s = input[i].toDouble()
            sum += s * s
        }
        val rms = Math.sqrt(sum / Math.max(1, length))

        // update noise floor estimate: if current rms lower, adapt down quickly
        noiseRms = if (rms < noiseRms) rms else (alpha * noiseRms + (1 - alpha) * rms)

        // compute suppression gain: more suppression when rms near noise floor
        // ratio = noiseRms / (rms + 1e-12)
        val ratio = noiseRms / (rms + 1e-12)
        // map intensity to attenuation factor
        val attenuation = (ratio * intensity).coerceAtMost(1.0)
        val gain = (1.0 - attenuation).coerceAtLeast(0.0)

        val out = ShortArray(length)
        for (i in 0 until length) {
            var v = (input[i] * gain).toInt()
            if (v > Short.MAX_VALUE) v = Short.MAX_VALUE.toInt()
            if (v < Short.MIN_VALUE) v = Short.MIN_VALUE.toInt()
            out[i] = v.toShort()
        }

        return out
    }
}
