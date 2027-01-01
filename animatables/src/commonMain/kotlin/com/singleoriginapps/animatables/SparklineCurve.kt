package com.singleoriginapps.animatables

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path

// Allow the default spring's 12.6% overshoot even when a sample moves from min to max.
internal const val SparklineHeadroom = .13f

/** Normalized cubic control points, including the initial moveTo. Built only on data changes. */
internal class SparklineCurve private constructor(
    val x: FloatArray,
    val y: FloatArray,
) {
    val segments: Int get() = x.size / 3

    constructor(samples: List<Float>) : this(
        FloatArray(1 + 3 * samples.lastIndex.coerceAtLeast(1)),
        FloatArray(1 + 3 * samples.lastIndex.coerceAtLeast(1)),
    ) {
        y[0] = samples.firstOrNull() ?: .5f
        repeat(segments) { i ->
            val k = i * 3
            x[k + 1] = (i + .5f) / segments
            x[k + 2] = x[k + 1]
            x[k + 3] = (i + 1f) / segments
            y[k + 1] = y[k]
            y[k + 2] = samples.getOrNull(i + 1) ?: y[k]
            y[k + 3] = y[k + 2]
        }
    }

    // Subdivide the shorter path without moving it. Resampling just the y values
    // changes the curve at the first or last frame when the sample counts differ.
    fun expanded(count: Int): SparklineCurve {
        if (count == segments) return this
        require(count > segments)
        return SparklineCurve(subdivide(x, count), subdivide(y, count))
    }

    private fun subdivide(values: FloatArray, count: Int): FloatArray {
        val result = FloatArray(1 + count * 3)
        result[0] = values[0]
        var written = 0
        repeat(segments) { i ->
            var a = values[i * 3]
            var b = values[i * 3 + 1]
            var c = values[i * 3 + 2]
            val d = values[i * 3 + 3]
            val end = ((i + 1L) * count / segments).toInt()
            // De Casteljau split at 1 / remaining. Keep the right half for the next split.
            while (written < end - 1) {
                val t = 1f / (end - written)
                val ab = a + (b - a) * t
                val bc = b + (c - b) * t
                val cd = c + (d - c) * t
                val abc = ab + (bc - ab) * t
                val bcd = bc + (cd - bc) * t
                a = abc + (bcd - abc) * t
                b = bcd
                c = cd
                result[written * 3 + 1] = ab
                result[written * 3 + 2] = abc
                result[written * 3 + 3] = a
                written++
            }
            result[written * 3 + 1] = b
            result[written * 3 + 2] = c
            result[written * 3 + 3] = d
            written++
        }
        return result
    }

    fun trace(path: Path, start: Float, span: Float, top: Float, height: Float): Offset {
        fun px(i: Int) = start + span * x[i]
        fun py(i: Int) = top + height * (1f + SparklineHeadroom - y[i]) / (1f + 2 * SparklineHeadroom)
        path.reset()
        path.moveTo(start, py(0))
        for (i in 1 until x.size step 3) {
            path.cubicTo(px(i), py(i), px(i + 1), py(i + 1), px(i + 2), py(i + 2))
        }
        return Offset(start + span, py(y.lastIndex))
    }

    companion object {
        fun buffer(segments: Int): SparklineCurve =
            SparklineCurve(FloatArray(1 + 3 * segments), FloatArray(1 + 3 * segments))
    }
}

/** Owns its scratch curve. No new sample lists, boxing or resampling during drawing. */
internal class SparklineMorph(start: SparklineCurve, private val target: SparklineCurve) {
    private val count = maxOf(start.segments, target.segments)
    private val from = start.expanded(count)
    private val to = target.expanded(count)
    private val frame = SparklineCurve.buffer(count)

    fun at(fraction: Float): SparklineCurve {
        if (fraction == 1f) return target
        if (fraction <= 0f || !fraction.isFinite()) return from
        // Never reverse the horizontal order, even with an underdamped caller spec.
        val tx = fraction.coerceAtMost(1f)
        for (i in frame.x.indices) {
            frame.x[i] = from.x[i] + (to.x[i] - from.x[i]) * tx
            frame.y[i] = (from.y[i] + (to.y[i] - from.y[i]) * fraction)
                .coerceIn(-SparklineHeadroom, 1f + SparklineHeadroom)
        }
        return frame
    }
}
