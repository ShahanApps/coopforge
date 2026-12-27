package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Base64
import com.example.data.SynthWaveform
import com.example.data.VoiceSlot
import com.example.data.VoiceSynthParams
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

object VoiceSynthEngine {
    const val SAMPLE_RATE = 22050

    fun synthesizePcm16(params: VoiceSynthParams, sampleRate: Int = SAMPLE_RATE): ShortArray {
        val totalSamples = ((params.durationMs / 1000f) * sampleRate).toInt().coerceIn(512, sampleRate * 3)
        val attackSamples = ((params.attackMs / 1000f) * sampleRate).toInt().coerceAtLeast(1)
        val decaySamples = ((params.decayMs / 1000f) * sampleRate).toInt().coerceAtLeast(1)
        val out = ShortArray(totalSamples)
        val rng = Random(42)
        var phase = 0.0
        for (i in 0 until totalSamples) {
            val t = i.toFloat() / totalSamples.toFloat()
            val vib = sin(2.0 * PI * params.vibratoHz * (i.toDouble() / sampleRate)) * params.vibratoDepth
            val freq = (params.startFreqHz + (params.endFreqHz - params.startFreqHz) * t + vib.toFloat())
                .coerceIn(40f, 4000f)
            phase += (2.0 * PI * freq) / sampleRate
            val normPhase = ((phase / (2.0 * PI)) % 1.0 + 1.0) % 1.0
            val raw = when (params.waveform) {
                SynthWaveform.SINE -> sin(phase)
                SynthWaveform.TRIANGLE -> if (normPhase < 0.5) (4.0 * normPhase - 1.0) else (3.0 - 4.0 * normPhase)
                SynthWaveform.SQUARE -> if (normPhase < 0.5) 0.78 else -0.78
                SynthWaveform.SAW -> 2.0 * normPhase - 1.0
                SynthWaveform.NOISE -> rng.nextDouble(-0.85, 0.85)
            }
            val envAttack = if (i < attackSamples) i.toFloat() / attackSamples else 1f
            val envDecay = if (i > totalSamples - decaySamples) {
                ((totalSamples - i).toFloat() / decaySamples).coerceIn(0f, 1f)
            } else {
                1f
            }
            val amp = (raw * envAttack * envDecay * params.volume.coerceIn(0.05f, 1f)).coerceIn(-1.0, 1.0)
            out[i] = (amp * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun encodeWav(samples: ShortArray, sampleRate: Int = SAMPLE_RATE): ByteArray {
        val dataBytes = samples.size * 2
        val buf = ByteBuffer.allocate(44 + dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray(Charsets.US_ASCII))
        buf.putInt(36 + dataBytes)
        buf.put("WAVE".toByteArray(Charsets.US_ASCII))
        buf.put("fmt ".toByteArray(Charsets.US_ASCII))
        buf.putInt(16) // PCM chunk size
        buf.putShort(1) // AudioFormat PCM
        buf.putShort(1) // Mono
        buf.putInt(sampleRate)
        buf.putInt(sampleRate * 2) // ByteRate
        buf.putShort(2) // BlockAlign
        buf.putShort(16) // BitsPerSample
        buf.put("data".toByteArray(Charsets.US_ASCII))
        buf.putInt(dataBytes)
        samples.forEach { buf.putShort(it) }
        return buf.array()
    }

    fun exportSlotBytes(slot: VoiceSlot): ByteArray {
        val b64 = slot.customAudioBase64
        if (!b64.isNullOrEmpty()) {
            return runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrElse {
                encodeWav(synthesizePcm16(slot.synth))
            }
        }
        return encodeWav(synthesizePcm16(slot.synth))
    }

    suspend fun playPreview(params: VoiceSynthParams) = withContext(Dispatchers.Default) {
        runCatching {
            val pcm = synthesizePcm16(params)
            val byteBuf = ByteArrayOutputStream(pcm.size * 2)
            pcm.forEach { s ->
                byteBuf.write(s.toInt() and 0xFF)
                byteBuf.write((s.toInt() ushr 8) and 0xFF)
            }
            val audioData = byteBuf.toByteArray()
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(audioData.size.coerceAtLeast(2048))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(audioData, 0, audioData.size)
            track.play()
            kotlinx.coroutines.delay((params.durationMs + 80).toLong())
            track.stop()
            track.release()
        }
    }
}
