package tj.loop.focus

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesizes ambient sound in real time (no audio files), mirroring the
 * Web Audio version: brown noise, rain, soft tone drone, alpha pulse.
 */
class SoundEngine {
    private companion object {
        const val RATE = 44100
    }

    @Volatile private var gain = 0f
    @Volatile private var running = false
    private var thread: Thread? = null
    private var track: AudioTrack? = null

    fun setGain(g: Float) {
        gain = g.coerceIn(0f, 1f)
    }

    fun start(mode: SoundMode, initialGain: Float) {
        stop()
        gain = initialGain
        running = true
        val minBuf = AudioTrack.getMinBufferSize(
            RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        val t = buildTrack(maxOf(minBuf, 4096) * 2)
        track = t
        t.play()
        thread = Thread {
            val buf = ShortArray(2048)
            var brown = 0.0
            var lpHi = 0.0
            var lpLo = 0.0
            var phaseA = 0.0
            var phaseB = 0.0
            // one-pole low-pass coefficients
            val aHi = 1 - exp(-2 * PI * 2800 / RATE)
            val aLo = 1 - exp(-2 * PI * 450 / RATE)
            val aBrown = 1 - exp(-2 * PI * 420 / RATE)
            var brownLp = 0.0
            while (running) {
                val g = gain
                for (i in buf.indices) {
                    val white = Random.nextDouble() * 2 - 1
                    val s: Double = when (mode) {
                        SoundMode.BROWN -> {
                            brown = (brown + 0.02 * white) / 1.02
                            brownLp += aBrown * (brown * 3.2 - brownLp)
                            brownLp * 2.2
                        }
                        SoundMode.RAIN -> {
                            lpHi += aHi * (white - lpHi)
                            lpLo += aLo * (white - lpLo)
                            (lpHi - lpLo) * 1.6
                        }
                        SoundMode.TONE -> {
                            phaseA += 2 * PI * 146.83 / RATE
                            phaseB += 2 * PI * 220.0 / RATE
                            (sin(phaseA) + 0.35 * sin(phaseB)) * 0.55
                        }
                        SoundMode.ALPHA -> {
                            phaseA += 2 * PI * 174.0 / RATE
                            phaseB += 2 * PI * 184.0 / RATE
                            (sin(phaseA) + sin(phaseB)) * 0.45
                        }
                    }
                    buf[i] = (s.coerceIn(-1.0, 1.0) * g * Short.MAX_VALUE).toInt().toShort()
                }
                try {
                    t.write(buf, 0, buf.size)
                } catch (e: Exception) {
                    break
                }
            }
        }.also { it.isDaemon = true; it.start() }
    }

    fun stop() {
        running = false
        thread?.join(300)
        thread = null
        track?.let {
            runCatching { it.stop() }
            it.release()
        }
        track = null
    }

    /** Short three-note chime. [uplifting] = break finished; otherwise focus finished. */
    fun chime(uplifting: Boolean) {
        val notes = if (uplifting) doubleArrayOf(523.25, 659.25, 783.99)
        else doubleArrayOf(659.25, 523.25, 392.0)
        Thread {
            val noteLen = (RATE * 0.8).toInt()
            val step = (RATE * 0.16).toInt()
            val total = step * (notes.size - 1) + noteLen
            val pcm = DoubleArray(total)
            notes.forEachIndexed { idx, f ->
                val start = idx * step
                for (n in 0 until noteLen) {
                    val t = n.toDouble() / RATE
                    val env = if (t < 0.03) t / 0.03 else exp(-(t - 0.03) * 5.5)
                    pcm[start + n] += sin(2 * PI * f * t) * env * 0.35
                }
            }
            val out = ShortArray(total) { (pcm[it].coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort() }
            val t = buildTrack(out.size * 2, static = true)
            t.write(out, 0, out.size)
            t.play()
            Thread.sleep(1400)
            runCatching { t.stop() }
            t.release()
        }.also { it.isDaemon = true; it.start() }
    }

    private fun buildTrack(bytes: Int, static: Boolean = false): AudioTrack =
        AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(if (static) AudioTrack.MODE_STATIC else AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(bytes)
            .build()
}
