package com.example.audio_enhancers

import kotlin.math.*

/**
 * Lightweight real-time spectral noise reducer.
 * - FFT size: 512 (configurable)
 * - Hop size: 160 (10ms at 16kHz)
 * - Overlap-add with Hann window
 *
 * This is a fallback, pure-Kotlin implementation suitable for testing and
 * demonstration. For production use, prefer RNNoise or WebRTC NS via native
 * integration for better quality and efficiency.
 */
class AudioProcessor(
    private val sampleRate: Int = 16000,
    // use smaller FFT by default for lower CPU and latency
    val fftSize: Int = 256,
    private val hopSize: Int = 80
) {
    private val window = DoubleArray(fftSize) { i ->
        0.5 * (1 - cos(2.0 * Math.PI * i / fftSize)) // Hann
    }

    // circular input buffer
    private val inBuf = DoubleArray(fftSize)
    private var inPos = 0

    // overlap-add output buffer
    private val outBuf = DoubleArray(fftSize)
    private var outPos = 0

    // noise magnitude estimate (smoothed minimum statistics)
    private val noiseMag = DoubleArray(fftSize / 2 + 1) { 1e-8 }

    // smoothing factors
    private val noiseSmooth = 0.98

    // processing tuning
    var intensity: Double = 0.5 // 0.0-1.0
    var mode: Int = 1 // 0 low,1 medium,2 high

    // temporary arrays
    private val real = DoubleArray(fftSize)
    private val imag = DoubleArray(fftSize)

    // simple FFT implementation (Cooley-Tukey, radix-2)
    private val fft = FFT(fftSize)

    /**
     * Feed raw PCM samples and produce processed samples when available.
     * Returns list of shorts to write to output (may be empty if not enough
     * samples yet).
     */
    fun process(input: ShortArray, length: Int): ShortArray {
        val outList = DoubleArray(length)
        var outCount = 0

        var i = 0
        while (i < length) {
            val s = input[i].toDouble()
            // write to input circular buffer
            inBuf[inPos] = s
            inPos++
            if (inPos >= fftSize) inPos = 0

            // when we have hopSize new samples, run a frame (overlap-add)
            if ((i % hopSize) == hopSize - 1) {
                // gather frame with wrap
                var idx = 0
                val start = (inPos + fftSize - hopSize) % fftSize
                // copy fftSize samples ending at inPos
                for (k in 0 until fftSize) {
                    val pos = (inPos + k) % fftSize
                    real[k] = inBuf[pos] * window[k]
                    imag[k] = 0.0
                }

                // forward FFT
                fft.fft(real, imag)

                // spectral gating (Wiener-like gain with smoothed noise estimate)
                val half = fftSize / 2
                for (bin in 0..half) {
                    val re = real[bin]
                    val im = imag[bin]
                    val mag = sqrt(re * re + im * im) + 1e-12

                    // update noise estimate (smoothed minimum-style)
                    noiseMag[bin] = if (mag < noiseMag[bin]) {
                        // quick adaptation downwards
                        mag
                    } else {
                        // slow upward adaptation to avoid reducing speech
                        noiseMag[bin] * 0.995 + mag * 0.005
                    }

                    // compute Wiener-like gain: g = s2 / (s2 + beta * n2)
                    val n2 = noiseMag[bin] * noiseMag[bin]
                    val s2 = mag * mag

                    // mode multiplier: low=0.5, medium=1.0, high=1.5 (less aggressive baseline)
                    val modeMul = when (mode) {
                        0 -> 0.5
                        1 -> 1.0
                        2 -> 1.5
                        else -> 1.0
                    }

                    // beta controls noise scaling; keep base small to preserve speech
                    // increase non-linear sensitivity to intensity so UI change is more audible
                    val intensityPow = intensity * intensity
                    val beta = 0.3 + intensityPow * 2.0 * modeMul

                    var g = s2 / (s2 + beta * n2 + 1e-12)

                    // dynamic minimum gain: higher intensity => lower floor
                    val minGain = (0.5 - 0.3 * intensity).coerceAtLeast(0.15)
                    if (g < minGain) g = minGain
                    if (g.isNaN()) g = 1.0

                    // apply symmetrical gain to real/imag
                    real[bin] *= g
                    imag[bin] *= g
                    if (bin > 0 && bin < half) { // mirror bins for full FFT
                        val j = fftSize - bin
                        real[j] = real[bin]
                        imag[j] = -imag[bin]
                    }
                }

                // inverse FFT
                fft.ifft(real, imag)

                // overlap-add into outBuf
                for (k in 0 until fftSize) {
                    outBuf[k] += real[k] * window[k]
                }

                // produce hopSize samples
                for (h in 0 until hopSize) {
                    val sample = outBuf[outPos]
                    // shift buffer element
                    outList[outCount++] = sample
                    outBuf[outPos] = 0.0
                    outPos++
                    if (outPos >= fftSize) outPos = 0
                }
            }

            i++
        }

        // convert to ShortArray
        val shorts = ShortArray(outCount)
        for (j in 0 until outCount) {
            var v = outList[j]
            // apply soft clipping
            if (v > Short.MAX_VALUE) v = Short.MAX_VALUE.toDouble()
            if (v < Short.MIN_VALUE) v = Short.MIN_VALUE.toDouble()
            shorts[j] = v.toInt().toShort()
        }

        return shorts
    }

    // Simple FFT implementation
    private class FFT(val n: Int) {
        private val cosTable: DoubleArray
        private val sinTable: DoubleArray

        init {
            val size = n
            cosTable = DoubleArray(size / 2)
            sinTable = DoubleArray(size / 2)
            for (i in 0 until size / 2) {
                cosTable[i] = cos(2.0 * Math.PI * i / size)
                sinTable[i] = sin(2.0 * Math.PI * i / size)
            }
        }

        fun fft(real: DoubleArray, imag: DoubleArray) {
            val n = real.size
            var j = 0
            // bit-reverse
            for (i in 1 until n - 1) {
                var bit = n shr 1
                while (j and bit != 0) {
                    j = j xor bit
                    bit = bit shr 1
                }
                j = j xor bit

                if (i < j) {
                    val tr = real[i]
                    real[i] = real[j]
                    real[j] = tr
                    val ti = imag[i]
                    imag[i] = imag[j]
                    imag[j] = ti
                }
            }

            var size = 2
            while (size <= n) {
                val halfsize = size / 2
                val tablestep = n / size
                var i = 0
                while (i < n) {
                    var k = 0
                    var j2 = i
                    while (k < halfsize) {
                        val l = j2 + halfsize
                        val tpre = real[l] * cosTable[k * tablestep] + imag[l] * sinTable[k * tablestep]
                        val tpim = -real[l] * sinTable[k * tablestep] + imag[l] * cosTable[k * tablestep]

                        real[l] = real[j2] - tpre
                        imag[l] = imag[j2] - tpim
                        real[j2] += tpre
                        imag[j2] += tpim

                        k++
                        j2++
                    }
                    i += size
                }
                size = size shl 1
            }
        }

        fun ifft(real: DoubleArray, imag: DoubleArray) {
            // conjugate, fft, conjugate, scale
            for (i in real.indices) imag[i] = -imag[i]
            fft(real, imag)
            for (i in real.indices) {
                real[i] = real[i] / n
                imag[i] = -imag[i] / n
            }
        }
    }
}
