package com.singleoriginapps.animatables

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class Phase1To3ZeroScaleTest {
    @get:Rule
    val compose = createComposeRule(
        ComposeUiTestConfig(
            effectContext = object : MotionDurationScale {
                override val scaleFactor: Float = 0f
            }
        )
    )

    @Test
    fun phase1LoadingAndFeedbackStayStaticAndLegibleAtZeroScale() {
        val replay = mutableIntStateOf(0)
        val actionState = mutableStateOf(AsyncActionState.Working)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme {
                Column(
                    Modifier.background(Color.White).padding(16.dp).testTag("phase1"),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SkeletonGroup {
                        Skeleton(Modifier.size(120.dp, 16.dp))
                        Skeleton(Modifier.size(80.dp, 16.dp))
                    }
                    LoadingDots(label = "Chargement")
                    ErrorMark(label = "Erreur", replayKey = replay.intValue)
                    AsyncActionButton(
                        state = actionState.value,
                        onClick = {},
                        label = "Enregistrer",
                        workingLabel = "Enregistrement…",
                        successLabel = "Enregistré",
                        errorLabel = "Réessayer",
                        widthPolicy = ActionButtonWidth.WidestLabel,
                    )
                }
            }
        }
        compose.mainClock.advanceTimeBy(32)
        val initial = compose.onNodeWithTag("phase1").captureToImage()
        compose.mainClock.advanceTimeBy(600)
        // Infinite skeleton/dots pulses and settled error mark stay completely static.
        assertEquals(0, zeroScaleDiffPixels(initial, compose.onNodeWithTag("phase1").captureToImage()))

        // Replay of ErrorMark stays static at rest; action button transitions immediately.
        compose.runOnIdle { replay.intValue++; actionState.value = AsyncActionState.Success }
        compose.mainClock.advanceTimeBy(32)
        compose.onNodeWithText("Enregistré").assertExists()
        compose.onNodeWithText("Enregistrement…").assertDoesNotExist()
        compose.onNodeWithContentDescription("Chargement").assertExists()
        compose.onNodeWithContentDescription("Erreur").assertExists()
    }

    @Test
    fun phase2EverydayComponentsSettleImmediatelyAtZeroScale() {
        val index = mutableIntStateOf(0)
        val expanded = mutableStateOf(false)
        val metric = mutableFloatStateOf(10f)
        val seconds = mutableLongStateOf(59L)
        val page = mutableIntStateOf(0)
        val trigger = mutableIntStateOf(0)
        val longText =
            "First sentence of a long paragraph that wraps across several lines. " +
                "Second sentence ensuring the disclosure toggle appears."
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme {
                val shared by animateMetricAsState(metric.floatValue)
                Column(
                    Modifier.width(240.dp).background(Color.White).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RotatingText(listOf("One", "Two"), index.intValue)
                    ExpandableText(
                        text = longText,
                        expanded = expanded.value,
                        onExpandedChange = { expanded.value = it },
                        modifier = Modifier.testTag("exp"),
                    )
                    StaggeredContent(count = 2) { i -> Text("Stagger $i") }
                    AnimatedNumber(metric.floatValue, modifier = Modifier.testTag("num"))
                    Text("Shared:${shared.toInt()}")
                    AnimatedTimer(seconds.longValue)
                    AnimatedPageIndicator(page.intValue, 4, "Page ${page.intValue + 1} of 4", Modifier.testTag("pg"))
                    AnimatedStepIndicator(page.intValue, 4, "Step ${page.intValue + 1} of 4", Modifier.testTag("st"))
                    Box(Modifier.testTag("mods").padding(8.dp)) {
                        Button(
                            onClick = {},
                            modifier = Modifier.shake(trigger.intValue).pulse(trigger.intValue),
                        ) { Text("Action") }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(32)
        compose.onNodeWithText("One").assertExists()
        compose.onNodeWithText("Stagger 0").assertExists()
        compose.onNodeWithText("Stagger 1").assertExists()
        compose.onNodeWithContentDescription("00:59").assertExists()

        val collapsedHeight = compose.onNodeWithTag("exp").fetchSemanticsNode().boundsInRoot.height
        val modsRest = compose.onNodeWithTag("mods").captureToImage()
        val page0 = compose.onNodeWithTag("pg").captureToImage()
        val step0 = compose.onNodeWithTag("st").captureToImage()

        // Mutate every state; all must reflect the final target immediately without waiting for animations.
        compose.onNodeWithText("Read more").performClick()
        compose.runOnIdle {
            index.intValue = 1
            metric.floatValue = 250f
            seconds.longValue = 60L
            page.intValue = 3
            trigger.intValue++
        }
        compose.mainClock.advanceTimeBy(32)

        compose.onNodeWithText("Two").assertExists()
        compose.onNodeWithText("Show less").assertExists()
        assertTrue(compose.onNodeWithTag("exp").fetchSemanticsNode().boundsInRoot.height > collapsedHeight)
        compose.onNodeWithContentDescription("250").assertExists()
        compose.onNodeWithText("Shared:250").assertExists()
        compose.onNodeWithContentDescription("01:00").assertExists()
        compose.onNodeWithContentDescription("Page 4 of 4").assertExists()
        compose.onNodeWithContentDescription("Step 4 of 4").assertExists()
        assertTrue(zeroScaleDiffPixels(page0, compose.onNodeWithTag("pg").captureToImage()) > 10)
        assertTrue(zeroScaleDiffPixels(step0, compose.onNodeWithTag("st").captureToImage()) > 10)
        assertEquals(0, zeroScaleDiffPixels(modsRest, compose.onNodeWithTag("mods").captureToImage()))
    }

    @Test
    fun phase3StreamingTimelineWaveformAndCaptionSettleImmediatelyAtZeroScale() {
        val stream = mutableStateOf(
            buildAnnotatedString {
                append("Ready in ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Lisbon") }
            }
        )
        val tasks = mutableStateOf(
            listOf(
                TimelineTask("Prepare", TaskStatus.Complete, "Done"),
                TimelineTask("Upload", TaskStatus.Active, "Uploading"),
                TimelineTask("Notify", TaskStatus.Failed, "Offline"),
            )
        )
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme {
                Column(
                    Modifier.width(240.dp).background(Color.White).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StreamingText(stream.value, Modifier.testTag("stream"))
                    TaskTimeline(tasks.value)
                    PlaybackWaveform(listOf(0.2f, 0.8f, 0.5f), 0.5f, {}, label = "Position")
                    LiveCaptionText("Meet me by the river", 0..3)
                }
            }
        }
        compose.mainClock.advanceTimeBy(32)
        val streamFrame1 = compose.onNodeWithTag("stream").captureToImage()
        compose.mainClock.advanceTimeBy(1000)
        // At scale 0, words render at full opacity immediately and do not continue fading.
        assertEquals(0, zeroScaleDiffPixels(streamFrame1, compose.onNodeWithTag("stream").captureToImage()))

        compose.runOnIdle {
            stream.value = buildAnnotatedString {
                append(stream.value)
                append(" now.")
            }
        }
        compose.mainClock.advanceTimeBy(32)
        val appendedImmediate = compose.onNodeWithTag("stream").captureToImage()
        compose.mainClock.advanceTimeBy(1000)
        assertEquals(0, zeroScaleDiffPixels(appendedImmediate, compose.onNodeWithTag("stream").captureToImage()))
        compose.onNodeWithText("Ready in Lisbon now.").assertExists()
        compose.onNodeWithText("Prepare", substring = true).assertExists()
        compose.onNodeWithText("Offline", substring = true).assertExists()
        compose.onNodeWithContentDescription("Position").assertExists()
        compose.onNodeWithText("Meet me by the river").assertExists()
    }
}

private fun zeroScaleDiffPixels(first: ImageBitmap, second: ImageBitmap): Int {
    assertEquals(first.width, second.width)
    assertEquals(first.height, second.height)
    val a = first.toPixelMap()
    val b = second.toPixelMap()
    var changed = 0
    for (y in 0 until first.height) {
        for (x in 0 until first.width) {
            if (a[x, y] != b[x, y]) changed++
        }
    }
    return changed
}
