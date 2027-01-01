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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(InternalComposeUiApi::class)
class MotionComponentsJvmTest {
    private class Frames(content: @Composable () -> Unit) : AutoCloseable {
        private val clock = VirtualClockDispatcher()
        private val scene = ImageComposeScene(width = 240, height = 200, coroutineContext = clock) {
            MaterialTheme { Box { content() } }
        }

        fun advance(frames: Int = 1): ByteArray {
            repeat(frames - 1) { clock.step(scene, 16_000_000L).close() }
            return clock.step(scene, 16_000_000L).use { it.encodeToData()!!.use { data -> data.bytes } }
        }

        override fun close() = scene.close()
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
