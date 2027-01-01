package com.singleoriginapps.animatables

import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import javax.imageio.ImageIO
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(InternalComposeUiApi::class)
class MotionComponentsJvmTest {
    private class Frames(
        context: CoroutineContext = EmptyCoroutineContext,
        content: @Composable () -> Unit,
    ) : AutoCloseable {
        private val clock = VirtualClockDispatcher()
        private val scene = ImageComposeScene(width = 240, height = 200, coroutineContext = clock + context) {
            MaterialTheme { Box { content() } }
        }

        fun advance(frames: Int = 1): ByteArray {
            repeat(frames - 1) { clock.step(scene, 16_000_000L).close() }
            return clock.step(scene, 16_000_000L).use { it.encodeToData()!!.use { data -> data.bytes } }
        }

        override fun close() = scene.close()
    }

    @Test
    fun everyOutcomeSharesSuccessEntryAndSoftExitWithoutAColorFlash() {
        var status by mutableStateOf<CheckStatus?>(null)
        val colors = lightColorScheme(
            primaryContainer = Color.Green, tertiaryContainer = Color.Yellow, errorContainer = Color.Red,
        )
        Frames {
            MaterialTheme(colorScheme = colors) {
                Column {
                    StatusCheck(status)
                    // Leave space for the translated layer and its blur fringe.
                    Box(Modifier.size(48.dp))
                    SuccessCheck(status != null)
                }
            }
        }.use { frames ->
            fun compareEdges(png: ByteArray, soft: Boolean) {
                val image = ImageIO.read(png.inputStream())
                // Different layer origins can round individual Skia blur samples differently.
                // Compare the entire silhouette, independently of the color and symbol.
                var alphaDifference = 0
                var translucent = 0
                for (y in 0 until 48) for (x in 0 until 48) {
                    val alpha = image.getRGB(x, y) ushr 24
                    val reference = image.getRGB(x, y + 96) ushr 24
                    alphaDifference += kotlin.math.abs(alpha - reference)
                    if (alpha in 8..245) translucent++
                }
                assertTrue(alphaDifference < 48 * 48 * 2, "Circle alpha difference $alphaDifference")
                if (soft) assertTrue(translucent > 500, "Only $translucent soft pixels")
            }
            val pending = frames.advance(24)
            for (outcome in CheckStatus.entries) {
                status = outcome
                compareEdges(frames.advance(5), soft = true)
                compareEdges(frames.advance(50), soft = false)
                status = null
                val clearing = frames.advance(7)
                compareEdges(clearing, soft = true)
                if (outcome == CheckStatus.Error) {
                    val rgb = ImageIO.read(clearing.inputStream()).getRGB(18, 24)
                    assertTrue((rgb shr 16 and 255) > (rgb shr 8 and 255))
                }
                assertContentEquals(pending, frames.advance(32))
            }
        }
    }

    @Test
    fun captionHighlightRemainsVisibleOnMatchingContainerAndMovesWithTheWord() {
        var range by mutableStateOf<IntRange?>(null)
        val colors = lightColorScheme(primary = Color.Blue, primaryContainer = Color.White)
        Frames {
            MaterialTheme(colorScheme = colors) {
                LiveCaptionText("Alarm set for seven", range, Modifier.width(230.dp).background(Color.White))
            }
        }.use { frames ->
            fun bluePixels(): List<Int> {
                val image = ImageIO.read(frames.advance(3).inputStream())
                return (0 until 230 * 90).filter { image.getRGB(it % 230, it / 230) == 0xff0000ff.toInt() }
            }
            assertTrue(bluePixels().isEmpty())
            range = 0..4
            val first = bluePixels()
            range = 14..18
            val last = bluePixels()
            assertTrue(first.size > 300 && last.size > 300)
            assertTrue(first.maxOf { it % 230 } < last.minOf { it % 230 })
            range = 0..90
            assertTrue(bluePixels().isEmpty())
        }
    }

    @Test
    fun thinkingLabelsStayAtTheIndicatorEdgeAsTheyGrowAndShrink() {
        for (direction in LayoutDirection.entries) {
            var label by mutableStateOf("Checking departures")
            Frames {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    ThinkingStates(label, fromStart = true, modifier = Modifier.width(220.dp), active = false)
                }
            }.use { frames ->
                fun edge(png: ByteArray): Int {
                    val image = ImageIO.read(png.inputStream())
                    return (0 until 220).first { distance ->
                        val x = if (direction == LayoutDirection.Ltr) distance else 219 - distance
                        (0 until 40).any { y -> image.getRGB(x, y) ushr 24 > 100 }
                    }
                }
                val initial = edge(frames.advance(30))
                assertTrue(initial < 5, "$direction: first label inset $initial")
                for (next in listOf("Replying", "Reply complete", "Checking departures")) {
                    label = next
                    val inset = edge(frames.advance(25))
                    assertTrue(inset < 5, "$direction: $next inset $inset")
                }
            }
        }
    }

    @Test
    fun zeroSystemScaleSettlesPendingDelaysAndSuppressesFutureMotion() {
        val scale = object : MotionDurationScale {
            override var scaleFactor by mutableStateOf(1f)
        }
        var replay by mutableIntStateOf(0)
        Frames(scale) {
            StaggeredContent(3, replayKey = replay, staggerMillis = 500) {
                Box(Modifier.size(28.dp).breathe().background(Color.Black))
            }
        }.use { frames ->
            val entering = frames.advance(6)
            scale.scaleFactor = 0f
            val settled = frames.advance(3)
            assertFalse(entering.contentEquals(settled))
            val image = ImageIO.read(settled.inputStream())
            assertTrue((image.getRGB(10, 80) ushr 24) == 255)
            replay++
            assertContentEquals(settled, frames.advance(2))
            assertContentEquals(settled, frames.advance(90))
        }
    }

    @Test
    fun defaultSparklineReboundsInsidePlotEvenAfterSampleCountChanges() {
        var samples by mutableStateOf(listOf(0f, 1f))
        Frames {
            AnimatedSparkline(
                samples, "Trend", Modifier.size(200.dp, 120.dp),
                endDotRadius = 4.dp, showAreaFill = false, revealSpec = snap(),
            )
        }.use { frames ->
            fun tip(framesToDraw: Int = 1): Int {
                val image = ImageIO.read(frames.advance(framesToDraw).inputStream())
                return (0 until 120).first { image.getRGB(195, it) ushr 24 > 200 }
            }
            var start = tip(4)
            for (series in listOf(listOf(1f, 0f), listOf(0f, .2f, .4f, 1f))) {
                samples = series
                val positions = List(36) { tip() }
                val end = tip(60)
                val rebound = if (end > start) positions.max() - end else end - positions.min()
                assertTrue(rebound in 8..12, "Expected one visible rebound, got $positions")
                assertTrue(positions.min() >= 1 && positions.max() <= 111)
                assertTrue(kotlin.math.abs(positions.last() - end) <= 1)
                start = end
            }
        }
    }

    @Test
    fun keyedTasksKeepSettledMarksWhenReordered() {
        var tasks by mutableStateOf(listOf(
            TimelineTask("Send", TaskStatus.Failed, "Retry"),
            TimelineTask("Store", TaskStatus.Complete, "Saved"),
        ))
        Frames { TaskTimeline(tasks, taskKey = { it.name }) }.use { frames ->
            val before = frames.advance(80)
            tasks = tasks.reversed()
            val moved = frames.advance(3)
            assertFalse(before.contentEquals(moved))
            assertContentEquals(moved, frames.advance(80))
        }
    }

    @Test
    fun staggerExitsCanReverseAndOptOutRemovesRowsImmediately() {
        var shown by mutableStateOf(false)
        var motion by mutableStateOf(true)
        Frames {
            AnimatablesMotion(motion) {
                StaggeredContent(3, visible = shown, animateExit = true) {
                    Box(Modifier.size(30.dp).background(Color.Black))
                }
            }
        }.use { frames ->
            val empty = frames.advance(4)
            shown = true
            val full = frames.advance(80)
            assertFalse(full.contentEquals(empty))
            shown = false
            val leaving = frames.advance(7)
            assertFalse(leaving.contentEquals(empty))
            assertFalse(leaving.contentEquals(full))
            shown = true
            assertContentEquals(full, frames.advance(80))
            shown = false
            assertContentEquals(empty, frames.advance(80))
            shown = true
            frames.advance(80)
            shown = false
            frames.advance(5)
            motion = false
            assertContentEquals(empty, frames.advance(2))
        }
    }

    @Test
    fun originalStaggerCallsStillRemoveImmediately() {
        var shown by mutableStateOf(true)
        Frames {
            Column {
                StaggeredContent(1, visible = shown) { Text("One") }
                StaggeredContent(1, Modifier, shown, Unit, { Text("Two") })
            }
        }.use { frames ->
            val full = frames.advance(80)
            shown = false
            val empty = frames.advance(2)
            assertFalse(full.contentEquals(empty))
            assertContentEquals(empty, frames.advance(80))
        }
    }

    @Test
    fun reducedWaveformNeverReadsIncomingSamples() {
        var active by mutableStateOf(true)
        val levels = object : AbstractList<Float>() {
            override val size = 64
            override fun get(index: Int): Float = error("Unexpected audio read")
        }
        Frames {
            AnimatablesMotion(false) { AudioWaveform(levels, active, barCount = 96) }
        }.use { frames ->
            val profile = frames.advance(2)
            assertContentEquals(profile, frames.advance(8))
            active = false
            assertFalse(profile.contentEquals(frames.advance(2)))
        }
    }

    @Test
    fun timelineKeepsTheWholeCircleInPlaceThroughRecoveryAndReversal() {
        var status by mutableStateOf(TaskStatus.Failed)
        var motion by mutableStateOf(true)
        Frames {
            AnimatablesMotion(motion) { TaskTimeline(listOf(TimelineTask("Upload", status, status.name))) }
        }.use { frames ->
            // Only the mark occupies the first 32px. A second entrance would shift or
            // temporarily remove its opaque edge, even if both resting images look fine.
            fun silhouette(png: ByteArray): List<Boolean> {
                val image = ImageIO.read(png.inputStream())
                return List(32 * 64) { image.getRGB(it % 32, it / 32) ushr 24 > 240 }
            }
            val failed = frames.advance(72)
            val circle = silhouette(failed)
            assertTrue(circle.count { it } > 500)
            for (next in listOf(TaskStatus.Complete, TaskStatus.Failed, TaskStatus.Complete)) {
                status = next
                repeat(if (next == TaskStatus.Failed) 4 else 24) {
                    assertContentEquals(circle, silhouette(frames.advance()))
                }
            }
            val recovered = frames.advance(60)
            assertFalse(failed.contentEquals(recovered))
            motion = false
            assertContentEquals(recovered, frames.advance(2))
        }
    }

    @Test
    fun latestOutcomeWinsEvenWhenInterruptedDuringTheEntrance() {
        var status by mutableStateOf(CheckStatus.Error)
        var motion by mutableStateOf(true)
        Frames { AnimatablesMotion(motion) { StatusCheck(status) } }.use { frames ->
            frames.advance(5)
            for (next in CheckStatus.entries) {
                status = next
                frames.advance(4)
            }
            status = CheckStatus.Warning
            val warning = frames.advance(90)
            motion = false
            assertContentEquals(warning, frames.advance(2))
            status = CheckStatus.Success
            val success = frames.advance(2)
            assertFalse(warning.contentEquals(success))
            assertContentEquals(success, frames.advance(60))
        }
    }

    @Test
    fun overflowMaskAppliesOnlyWhenNeededAndFollowsTheParagraph() {
        var width by mutableIntStateOf(32)
        var text by mutableStateOf("Short")
        Frames {
            FadeOverflowText(text, Modifier.width(120.dp), fadeWidth = width.dp, color = Color.Black)
        }.use { frames ->
            val fitting = frames.advance(2)
            width = 0
            assertContentEquals(fitting, frames.advance(2))
            for (rtl in listOf(false, true)) {
                text = if (rtl) "שלום".repeat(12) else "Wide".repeat(12)
                width = 0
                val plain = ImageIO.read(frames.advance(2).inputStream())
                width = 32
                val masked = ImageIO.read(frames.advance(2).inputStream())
                var changed = 0
                for (x in 0 until 120) for (y in 0 until 48) {
                    if (plain.getRGB(x, y) != masked.getRGB(x, y)) {
                        // The line can end up to one glyph inside the clipping edge.
                        assertTrue(if (rtl) x < 48 else x >= 72, "Mask reached x=$x, rtl=$rtl")
                        changed++
                    }
                }
                assertTrue(changed > 10)
            }
        }
    }

    @Test
    fun fractionKeepsTheDividerAndDenominatorFixedAcrossACarry() {
        var numerator by mutableIntStateOf(9)
        Frames { AnimatedFraction(numerator, 12, Modifier.width(200.dp)) }.use { frames ->
            fun rightHalf(png: ByteArray): List<Int> {
                val image = ImageIO.read(png.inputStream())
                return List(100 * 60) { image.getRGB(100 + it % 100, it / 100) }
            }
            val before = frames.advance(4)
            val fixed = rightHalf(before)
            assertTrue(fixed.any { it != 0 })
            numerator++
            repeat(24) { assertContentEquals(fixed, rightHalf(frames.advance())) }
            assertFalse(before.contentEquals(frames.advance(60)))
        }
    }

    @Test
    fun sparklineRevealAndMorphHaveIndependentSpecs() {
        var values by mutableStateOf(listOf(1f, 3f, 2f))
        var motion by mutableStateOf(true)
        Frames {
            AnimatablesMotion(motion) {
                AnimatedSparkline(values, "Trend", animationSpec = snap(), revealSpec = tween(800))
            }
        }.use { frames ->
            val early = frames.advance(8)
            val revealed = frames.advance(60)
            assertFalse(early.contentEquals(revealed))
            values = listOf(3f, 2f, 4f, 1f)
            val updated = frames.advance(4)
            assertFalse(revealed.contentEquals(updated))
            motion = false
            assertContentEquals(updated, frames.advance(2))
        }
    }

    @Test
    fun feedbackAndFractionSettleAndDisablingMotionCancelsTheStagger() {
        var event by mutableIntStateOf(0)
        var motion by mutableStateOf(true)
        Frames {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AnimatablesMotion(motion) {
                    Column {
                        Shake(event) {
                            AnimatedFraction(9 + event, 12, Modifier.highlightOnChange(event))
                        }
                        StaggeredContent(3, staggerMillis = 120, replayKey = event, reverse = true) {
                            Text("Row $it")
                        }
                    }
                }
            }
        }.use { frames ->
            val resting = frames.advance(90)
            event++
            val moving = frames.advance(5)
            assertFalse(resting.contentEquals(moving))
            event++
            val settled = frames.advance(100)
            assertFalse(moving.contentEquals(settled))
            motion = false
            assertContentEquals(settled, frames.advance(2))
            motion = true
            event++
            frames.advance(4)
            motion = false
            val stopped = frames.advance(2)
            motion = true
            assertContentEquals(stopped, frames.advance(4))
            assertContentEquals(stopped, frames.advance(90))
        }
    }

    @Test
    fun pressCancellationAndBreathingReturnToRest() {
        val source = MutableInteractionSource()
        var active by mutableStateOf(false)
        Frames {
            Box(Modifier.size(100.dp).pressScale(source).breathe(active).background(Color.Black))
        }.use { frames ->
            val rest = frames.advance(4)
            val press = PressInteraction.Press(Offset.Zero)
            assertTrue(source.tryEmit(press))
            assertFalse(rest.contentEquals(frames.advance(20)))
            assertTrue(source.tryEmit(PressInteraction.Cancel(press)))
            assertContentEquals(rest, frames.advance(60))
            active = true
            assertFalse(rest.contentEquals(frames.advance(80)))
            active = false
            assertContentEquals(rest, frames.advance(60))
        }
    }
}
