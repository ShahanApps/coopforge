package com.example.render

import com.example.data.AnimationClip
import com.example.data.InterpMode
import com.example.data.Keyframe
import kotlin.math.PI
import kotlin.math.cos

data class BonePose(
    val rx: Float = 0f,
    val ry: Float = 0f,
    val rz: Float = 0f,
    val tx: Float = 0f,
    val ty: Float = 0f,
    val tz: Float = 0f
)

object AnimationEvaluator {
    fun sampleClip(clip: AnimationClip?, frame: Float): Map<String, BonePose> {
        if (clip == null) return emptyMap()
        val result = mutableMapOf<String, BonePose>()
        clip.tracks.forEach { (nodeId, rawKeys) ->
            if (rawKeys.isEmpty()) return@forEach
            val keys = rawKeys.sortedBy { it.frame }
            result[nodeId] = sampleTrack(keys, frame, clip.interpolation)
        }
        return result
    }

    fun sampleTrack(keys: List<Keyframe>, frame: Float, mode: InterpMode): BonePose {
        if (keys.isEmpty()) return BonePose()
        if (keys.size == 1 || frame <= keys.first().frame) {
            val k = keys.first()
            return BonePose(k.rx, k.ry, k.rz, k.tx, k.ty, k.tz)
        }
        if (frame >= keys.last().frame) {
            val k = keys.last()
            return BonePose(k.rx, k.ry, k.rz, k.tx, k.ty, k.tz)
        }
        var a = keys.first()
        var b = keys.last()
        for (i in 0 until keys.size - 1) {
            if (frame >= keys[i].frame && frame <= keys[i + 1].frame) {
                a = keys[i]
                b = keys[i + 1]
                break
            }
        }
        val span = (b.frame - a.frame).coerceAtLeast(1).toFloat()
        val rawT = ((frame - a.frame) / span).coerceIn(0f, 1f)
        val t = if (mode == InterpMode.SMOOTH) {
            (0.5 - 0.5 * cos(rawT * PI)).toFloat()
        } else {
            rawT
        }
        return BonePose(
            rx = lerp(a.rx, b.rx, t),
            ry = lerp(a.ry, b.ry, t),
            rz = lerp(a.rz, b.rz, t),
            tx = lerp(a.tx, b.tx, t),
            ty = lerp(a.ty, b.ty, t),
            tz = lerp(a.tz, b.tz, t)
        )
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
