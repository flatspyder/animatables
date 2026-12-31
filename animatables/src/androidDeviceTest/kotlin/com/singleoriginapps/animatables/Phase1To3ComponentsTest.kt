package com.singleoriginapps.animatables

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test

class Phase1To3ComponentsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun skeletonAndSkeletonGroupSynchronizePulsePauseAndRespectDisabledMotion() {
        val active = mutableStateOf(true)
        val motion = mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme {
                AnimatablesMotion(motion.value) {
                    SkeletonGroup(active = active.value) {
                        Column(
                            Modifier.background(Color.White).padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Skeleton(
                                modifier = Modifier.size(160.dp, 20.dp).testTag("sk1"),
                                shape = RoundedCornerShape(4.dp),
                            )
                            Skeleton(
                                modifier = Modifier.size(160.dp, 20.dp).testTag("sk2"),
                                shape = RoundedCornerShape(4.dp),
                            )
                        }
                    }
                }
            }
        }
        val t0a = compose.onNodeWithTag("sk1").captureToImage()
        val t0b = compose.onNodeWithTag("sk2").captureToImage()
        assertEquals(0, diffPixels(t0a, t0b))

        compose.mainClock.advanceTimeBy(425)
        val midA = compose.onNodeWithTag("sk1").captureToImage()
        val midB = compose.onNodeWithTag("sk2").captureToImage()
        assertTrue(diffPixels(t0a, midA) > 100)
        // Both bars in the group share the exact same clock phase.
        assertEquals(0, diffPixels(midA, midB))

        // Pausing the group settles children to a static opacity.
        compose.runOnIdle { active.value = false }
        compose.mainClock.advanceTimeBy(64)
        val paused1 = compose.onNodeWithTag("sk1").captureToImage()
        compose.mainClock.advanceTimeBy(500)
        val paused2 = compose.onNodeWithTag("sk1").captureToImage()
        assertEquals(0, diffPixels(paused1, paused2))

        // Motion opt-out also holds skeletons static even when active is true.
        compose.runOnIdle { active.value = true; motion.value = false }
        compose.mainClock.advanceTimeBy(64)
        val disabled1 = compose.onNodeWithTag("sk1").captureToImage()
        compose.mainClock.advanceTimeBy(500)
        val disabled2 = compose.onNodeWithTag("sk1").captureToImage()
        assertEquals(0, diffPixels(disabled1, disabled2))
    }

    @Test
    fun loadingDotsAnimatesPausesSupportsCustomLabelNullLabelAndColor() {
        val active = mutableStateOf(true)
        val motion = mutableStateOf(true)
        val tint = mutableStateOf(Color.Black)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme {
                AnimatablesMotion(motion.value) {
                    Column(Modifier.background(Color.White).padding(8.dp)) {
                        LoadingDots(
                            modifier = Modifier.testTag("dots"),
                            active = active.value,
                            label = "Chargement en cours",
                            color = tint.value,
                        )
                        LoadingDots(
                            modifier = Modifier.testTag("decorative"),
                            active = active.value,
                            label = null,
                        )
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Chargement en cours").assertExists()
        compose.onNodeWithTag("decorative")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))

        val first = compose.onNodeWithTag("dots").captureToImage()
        compose.mainClock.advanceTimeBy(350)
        val next = compose.onNodeWithTag("dots").captureToImage()
        assertTrue(diffPixels(first, next) > 10)

        compose.runOnIdle { active.value = false }
        compose.mainClock.advanceTimeBy(64)
        val paused1 = compose.onNodeWithTag("dots").captureToImage()
        compose.mainClock.advanceTimeBy(400)
        assertEquals(0, diffPixels(paused1, compose.onNodeWithTag("dots").captureToImage()))

        compose.runOnIdle { tint.value = Color.Red }
        compose.mainClock.advanceTimeBy(64)
        assertTrue(diffPixels(paused1, compose.onNodeWithTag("dots").captureToImage()) > 10)

        compose.runOnIdle { active.value = true; motion.value = false }
        compose.mainClock.advanceTimeBy(64)
        val disabled = compose.onNodeWithTag("dots").captureToImage()
        compose.mainClock.advanceTimeBy(500)
        assertEquals(0, diffPixels(disabled, compose.onNodeWithTag("dots").captureToImage()))
    }

    @Test
    fun errorMarkReplaysDrawsVisiblyAndMatchesDisabledRestingState() {
        val replay = mutableIntStateOf(0)
        val motion = mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme {
                AnimatablesMotion(motion.value) {
                    Box(Modifier.background(Color.White).padding(24.dp).testTag("host")) {
                        ErrorMark(
                            modifier = Modifier.testTag("error"),
                            label = "Échec de l’envoi",
                            replayKey = replay.intValue,
                        )
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Échec de l’envoi")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))

        compose.mainClock.advanceTimeBy(64)
        val early = compose.onNodeWithTag("host").captureToImage()
        compose.mainClock.advanceTimeBy(200)
        val mid = compose.onNodeWithTag("host").captureToImage()
        compose.mainClock.advanceTimeBy(1500)
        val settled = compose.onNodeWithTag("host").captureToImage()
        assertTrue(diffPixels(early, mid) > 20)
        assertTrue(diffPixels(mid, settled) > 20)

        // Replay restarts the entrance visibly.
        compose.runOnIdle { replay.intValue++ }
        compose.mainClock.advanceTimeBy(48)
        val replaying = compose.onNodeWithTag("host").captureToImage()
        assertTrue(diffPixels(settled, replaying) > 20)
        compose.mainClock.advanceTimeBy(1500)
        assertEquals(0, diffPixels(settled, compose.onNodeWithTag("host").captureToImage()))

        // Disabled motion resting state matches settled animated state pixel-for-pixel.
        compose.runOnIdle { motion.value = false }
        compose.mainClock.advanceTimeBy(64)
        assertEquals(0, diffPixels(settled, compose.onNodeWithTag("host").captureToImage()))
    }

    @Test
    fun rotatingTextWrapsRapidlyHandlesEmptyListAndOmitsLiveRegion() {
        val phrases = mutableStateOf(listOf("Explorer", "Créer", "Partager"))
        val index = mutableIntStateOf(0)
        val motion = mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme {
                AnimatablesMotion(motion.value) {
                    RotatingText(
                        texts = phrases.value,
                        index = index.intValue,
                        modifier = Modifier.testTag("rotating"),
                    )
                }
            }
        }
        compose.onNodeWithTag("rotating")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
        compose.onNodeWithText("Explorer").assertExists()

        // Rapid retargeting including negative wrap-around.
        compose.runOnIdle { index.intValue = 1 }
        compose.mainClock.advanceTimeBy(48)
        compose.runOnIdle { index.intValue = 4 } // 4 mod 3 == 1 ("Créer")
        compose.mainClock.advanceTimeBy(48)
        compose.runOnIdle { index.intValue = -1 } // -1 mod 3 == 2 ("Partager")
        compose.mainClock.advanceTimeBy(600)
        compose.onAllNodesWithText("Partager").assertCountEquals(1)
        compose.onNodeWithText("Explorer").assertDoesNotExist()

        // Empty list displays empty text safely.
        compose.runOnIdle { phrases.value = emptyList() }
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithTag("rotating").assertExists()

        // Disabled motion snaps immediately.
        compose.runOnIdle { phrases.value = listOf("Un", "Deux"); index.intValue = 0; motion.value = false }
        compose.mainClock.advanceTimeBy(16)
        compose.onNodeWithText("Un").assertExists()
        compose.runOnIdle { index.intValue = 1 }
        compose.mainClock.advanceTimeBy(16)
        compose.onNodeWithText("Deux").assertExists()
    }

    @Test
    fun expandableTextTogglesWithLocalizedLabelsCustomStyleAndOmitsButtonForShortText() {
        val expanded = mutableStateOf(false)
        val motion = mutableStateOf(true)
        val longParagraph =
            "Follow the river past the old mill and cross the wooden footbridge. " +
                "A narrow trail winds through tall pines to a quiet overlook above the entire valley."
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme {
                AnimatablesMotion(motion.value) {
                    Column(Modifier.width(240.dp)) {
                        ExpandableText(
                            text = "Short note",
                            expanded = false,
                            onExpandedChange = {},
                            collapsedLines = 2,
                            moreLabel = "Unused more",
                            lessLabel = "Unused less",
                        )
                        ExpandableText(
                            text = longParagraph,
                            expanded = expanded.value,
                            onExpandedChange = { expanded.value = it },
                            modifier = Modifier.testTag("expandable"),
                            collapsedLines = 2,
                            moreLabel = "Lire plus",
                            lessLabel = "Réduire",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(64)
        compose.onNodeWithText("Unused more").assertDoesNotExist()
        compose.onNodeWithText("Lire plus").assertExists()
        val collapsedHeight = compose.onNodeWithTag("expandable").fetchSemanticsNode().boundsInRoot.height

        // Expand and rapidly reverse mid-animation; button stays reachable.
        compose.onNodeWithText("Lire plus").performClick()
        compose.mainClock.advanceTimeBy(48)
        compose.onNodeWithText("Réduire").assertExists().performClick()
        compose.mainClock.advanceTimeBy(48)
        compose.onNodeWithText("Lire plus").assertExists().performClick()
        compose.mainClock.advanceTimeBy(800)
        val expandedHeight = compose.onNodeWithTag("expandable").fetchSemanticsNode().boundsInRoot.height
        assertTrue(expandedHeight > collapsedHeight)

        // Disabled motion snaps immediately.
        compose.runOnIdle { motion.value = false }
        compose.onNodeWithText("Réduire").performClick()
        compose.mainClock.advanceTimeBy(32)
        val snappedHeight = compose.onNodeWithTag("expandable").fetchSemanticsNode().boundsInRoot.height
        assertTrue(snappedHeight < expandedHeight)
    }

    @Test
    fun staggeredContentRevealsInOrderSupportsReplayVisibilityAndDisabledMotion() {
        val visible = mutableStateOf(true)
        val replay = mutableIntStateOf(0)
        val motion = mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme {
                AnimatablesMotion(motion.value) {
                    Box(Modifier.background(Color.White).padding(8.dp).testTag("staggerHost")) {
                        StaggeredContent(
                            count = 3,
                            visible = visible.value,
                            replayKey = replay.intValue,
                        ) { idx ->
                            Text("Row $idx", Modifier.padding(4.dp).testTag("row$idx"))
                        }
                    }
                }
            }
        }
        val frame0 = compose.onNodeWithTag("staggerHost").captureToImage()
        compose.mainClock.advanceTimeBy(120)
        val mid = compose.onNodeWithTag("staggerHost").captureToImage()
        compose.mainClock.advanceTimeBy(1200)
        val settled = compose.onNodeWithTag("staggerHost").captureToImage()
        assertTrue(diffPixels(frame0, mid) > 20)
        assertTrue(diffPixels(mid, settled) > 20)

        // Replay restarts from transparent.
        compose.runOnIdle { replay.intValue++ }
        compose.mainClock.advanceTimeBy(32)
        assertTrue(diffPixels(settled, compose.onNodeWithTag("staggerHost").captureToImage()) > 20)
        compose.mainClock.advanceTimeBy(1200)
        assertEquals(0, diffPixels(settled, compose.onNodeWithTag("staggerHost").captureToImage()))

        // Hiding removes items from composition immediately.
        compose.runOnIdle { visible.value = false }
        compose.mainClock.advanceTimeBy(16)
        compose.onNodeWithText("Row 0").assertDoesNotExist()
        compose.onNodeWithText("Row 2").assertDoesNotExist()

        // Disabled motion shows all items immediately on re-entry.
        compose.runOnIdle { motion.value = false; visible.value = true }
        compose.mainClock.advanceTimeBy(32)
        compose.onNodeWithText("Row 0").assertExists()
        compose.onNodeWithText("Row 2").assertExists()
        assertEquals(0, diffPixels(settled, compose.onNodeWithTag("staggerHost").captureToImage()))
    }

    @Test
    fun animatedNumberAndMetricAsStateInterpolateExposeTargetSemanticsAndRetarget() {
        val target = mutableFloatStateOf(100f)
        val motion = mutableStateOf(true)
        var latestMetric = 0f
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme {
                AnimatablesMotion(motion.value) {
                    val shared by animateMetricAsState(target.floatValue)
                    latestMetric = shared
                    Column {
                        AnimatedNumber(
                            value = target.floatValue,
                            modifier = Modifier.testTag("metric"),
                            format = { "${it.toInt()} €" },
                        )
                        Text("Shared:${shared.toInt()}", Modifier.testTag("shared"))
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("100 €").assertExists()

        // Semantics jumps immediately to target while visual metric interpolates.
        compose.runOnIdle { target.floatValue = 500f }
        compose.mainClock.advanceTimeBy(48)
        compose.onNodeWithContentDescription("500 €").assertExists()
        assertTrue(latestMetric > 100f && latestMetric < 500f)

        // Rapid retargeting converges cleanly to final value.
        compose.runOnIdle { target.floatValue = 250f }
        compose.mainClock.advanceTimeBy(32)
        compose.runOnIdle { target.floatValue = 840f }
        compose.mainClock.advanceTimeBy(1500)
        compose.onNodeWithContentDescription("840 €").assertExists()
        compose.onNodeWithText("Shared:840").assertExists()

        // Disabled motion snaps immediately.
        compose.runOnIdle { motion.value = false; target.floatValue = 42f }
        compose.mainClock.advanceTimeBy(16)
        compose.onNodeWithContentDescription("42 €").assertExists()
        compose.onNodeWithText("Shared:42").assertExists()
    }

    @Test
    fun animatedTimerRollsAcrossMinuteAndHourBoundariesAndSnapsWhenDisabled() {
        val seconds = mutableLongStateOf(58L)
        val motion = mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme {
                AnimatablesMotion(motion.value) {
                    AnimatedTimer(seconds = seconds.longValue, modifier = Modifier.testTag("timer"))
                }
            }
        }
        compose.onNodeWithContentDescription("00:58").assertExists()

        compose.runOnIdle { seconds.longValue = 59L }
        compose.mainClock.advanceTimeBy(48)
        compose.runOnIdle { seconds.longValue = 60L }
        compose.mainClock.advanceTimeBy(800)
        compose.onNodeWithContentDescription("01:00").assertExists()

        compose.runOnIdle { seconds.longValue = 3600L }
        compose.mainClock.advanceTimeBy(800)
        compose.onNodeWithContentDescription("1:00:00").assertExists()

        compose.runOnIdle { motion.value = false; seconds.longValue = 0L }
        compose.mainClock.advanceTimeBy(16)
        compose.onNodeWithContentDescription("00:00").assertExists()
    }

    @Test
    fun pageAndStepIndicatorsRetargetRespectRtlAndMatchDisabledRestingState() {
        val current = mutableIntStateOf(0)
        val direction = mutableStateOf(LayoutDirection.Ltr)
        val motion = mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalLayoutDirection provides direction.value) {
                    AnimatablesMotion(motion.value) {
                        Column(
                            Modifier.background(Color.White).padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AnimatedPageIndicator(
                                current = current.intValue,
                                count = 5,
                                label = "Page ${current.intValue + 1} sur 5",
                                modifier = Modifier.testTag("page"),
                            )
                            AnimatedStepIndicator(
                                current = current.intValue,
                                count = 5,
                                label = "Étape ${current.intValue + 1} sur 5",
                                modifier = Modifier.testTag("step"),
                            )
                        }
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Page 1 sur 5").assertExists()
        compose.onNodeWithContentDescription("Étape 1 sur 5").assertExists()

        val ltrPage0 = compose.onNodeWithTag("page").captureToImage()
        val ltrStep0 = compose.onNodeWithTag("step").captureToImage()

        // In RTL, current = 0 mirrors to the opposite horizontal side.
        compose.runOnIdle { direction.value = LayoutDirection.Rtl }
        compose.mainClock.advanceTimeBy(64)
        val rtlPage0 = compose.onNodeWithTag("page").captureToImage()
        val rtlStep0 = compose.onNodeWithTag("step").captureToImage()
        assertTrue(diffPixels(ltrPage0, rtlPage0) > 10)
        assertTrue(diffPixels(ltrStep0, rtlStep0) > 20)

        // Rapid retargeting back in LTR.
        compose.runOnIdle { direction.value = LayoutDirection.Ltr; current.intValue = 4 }
        compose.mainClock.advanceTimeBy(48)
        compose.runOnIdle { current.intValue = 2 }
        compose.mainClock.advanceTimeBy(1200)
        compose.onNodeWithContentDescription("Page 3 sur 5").assertExists()
        compose.onNodeWithContentDescription("Étape 3 sur 5").assertExists()
        val settledPage = compose.onNodeWithTag("page").captureToImage()
        val settledStep = compose.onNodeWithTag("step").captureToImage()

        compose.runOnIdle { motion.value = false }
        compose.mainClock.advanceTimeBy(32)
        assertEquals(0, diffPixels(settledPage, compose.onNodeWithTag("page").captureToImage()))
        assertEquals(0, diffPixels(settledStep, compose.onNodeWithTag("step").captureToImage()))
    }

    @Test
    fun shakeAndPulseAnimateOnTriggerKeepButtonInteractiveAndStayStaticWhenDisabled() {
        val shakeTrigger = mutableIntStateOf(0)
        val pulseTrigger = mutableIntStateOf(0)
        val motion = mutableStateOf(true)
        var clicks = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme {
                AnimatablesMotion(motion.value) {
                    Row(
                        Modifier.background(Color.White).padding(24.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        Box(Modifier.testTag("shakeHost").padding(12.dp)) {
                            Button(
                                onClick = { clicks++ },
                                modifier = Modifier.shake(shakeTrigger.intValue).testTag("shakeBtn"),
                            ) { Text("Submit") }
                        }
                        Box(Modifier.testTag("pulseHost").padding(12.dp)) {
                            Button(
                                onClick = { clicks++ },
                                modifier = Modifier.pulse(pulseTrigger.intValue).testTag("pulseBtn"),
                            ) { Text("Save") }
                        }
                    }
                }
            }
        }
        // Initial composition is static.
        val shakeRest = compose.onNodeWithTag("shakeHost").captureToImage()
        val pulseRest = compose.onNodeWithTag("pulseHost").captureToImage()
        compose.mainClock.advanceTimeBy(200)
        assertEquals(0, diffPixels(shakeRest, compose.onNodeWithTag("shakeHost").captureToImage()))
        assertEquals(0, diffPixels(pulseRest, compose.onNodeWithTag("pulseHost").captureToImage()))

        // Trigger both modifiers; both visibly animate and rapid re-trigger settles back to rest.
        compose.runOnIdle { shakeTrigger.intValue++; pulseTrigger.intValue++ }
        compose.mainClock.advanceTimeBy(48)
        assertTrue(diffPixels(shakeRest, compose.onNodeWithTag("shakeHost").captureToImage()) > 20)
        assertTrue(diffPixels(pulseRest, compose.onNodeWithTag("pulseHost").captureToImage()) > 20)

        compose.runOnIdle { shakeTrigger.intValue++; pulseTrigger.intValue++ }
        compose.mainClock.advanceTimeBy(1500)
        assertEquals(0, diffPixels(shakeRest, compose.onNodeWithTag("shakeHost").captureToImage()))
        assertEquals(0, diffPixels(pulseRest, compose.onNodeWithTag("pulseHost").captureToImage()))

        // Disabled motion suppresses both transforms completely.
        compose.runOnIdle { motion.value = false }
        compose.mainClock.advanceTimeBy(32)
        compose.runOnIdle { shakeTrigger.intValue++; pulseTrigger.intValue++ }
        compose.mainClock.advanceTimeBy(48)
        assertEquals(0, diffPixels(shakeRest, compose.onNodeWithTag("shakeHost").captureToImage()))
        assertEquals(0, diffPixels(pulseRest, compose.onNodeWithTag("pulseHost").captureToImage()))

        // Re-enable motion and verify both buttons stay interactive mid-animation (after exact
        // resting pixel checks, so Android's wall-clock RenderThread ripple does not taint diffs).
        compose.runOnIdle { motion.value = true }
        compose.mainClock.advanceTimeBy(32)
        compose.runOnIdle { shakeTrigger.intValue++; pulseTrigger.intValue++ }
        compose.mainClock.advanceTimeBy(48)
        assertTrue(diffPixels(shakeRest, compose.onNodeWithTag("shakeHost").captureToImage()) > 20)
        assertTrue(diffPixels(pulseRest, compose.onNodeWithTag("pulseHost").captureToImage()) > 20)
        compose.onNodeWithTag("shakeBtn").performClick()
        compose.onNodeWithTag("pulseBtn").performClick()
        compose.runOnIdle { assertEquals(2, clicks) }
    }

    @Test
    fun playbackWaveformSeeksSyncsExternalProgressSupportsEnabledAndRtl() {
        val progress = mutableFloatStateOf(0.2f)
        val enabled = mutableStateOf(true)
        val direction = mutableStateOf(LayoutDirection.Ltr)
        val peaks = List(64) { index -> (index % 8 + 1) / 8f }
        var seekCalls = 0
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalLayoutDirection provides direction.value) {
                    Box(Modifier.width(240.dp).background(Color.White).padding(8.dp).testTag("waveHost")) {
                        PlaybackWaveform(
                            peaks = peaks,
                            progress = progress.floatValue,
                            onSeek = {
                                seekCalls++
                                progress.floatValue = it
                            },
                            modifier = Modifier.testTag("waveform"),
                            label = "Position de lecture",
                            enabled = enabled.value,
                        )
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Position de lecture").assertIsEnabled()
        val ltrAt20 = compose.onNodeWithTag("waveHost").captureToImage()

        // Seek via accessibility action updates host progress and visual played region.
        compose.onNodeWithContentDescription("Position de lecture")
            .performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(0.8f)) }
        compose.runOnIdle {
            assertTrue(seekCalls >= 1)
            assertEquals(0.8f, progress.floatValue, 0.05f)
        }
        val ltrAt80 = compose.onNodeWithTag("waveHost").captureToImage()
        assertTrue(diffPixels(ltrAt20, ltrAt80) > 20)

        // External host progress update (including out-of-range/NaN clamping) syncs cleanly.
        compose.runOnIdle { progress.floatValue = Float.NaN }
        val atZero = compose.onNodeWithTag("waveHost").captureToImage()
        assertTrue(diffPixels(ltrAt80, atZero) > 20)

        // RTL mirrors played bars horizontally.
        compose.runOnIdle { progress.floatValue = 0.25f; direction.value = LayoutDirection.Ltr }
        val ltrAt25 = compose.onNodeWithTag("waveHost").captureToImage()
        compose.runOnIdle { direction.value = LayoutDirection.Rtl }
        val rtlAt25 = compose.onNodeWithTag("waveHost").captureToImage()
        assertTrue(diffPixels(ltrAt25, rtlAt25) > 20)

        // Disabling marks semantics disabled and visibly dims the track.
        compose.runOnIdle { direction.value = LayoutDirection.Ltr; enabled.value = false }
        compose.onNodeWithContentDescription("Position de lecture").assertIsNotEnabled()
        val disabledAt25 = compose.onNodeWithTag("waveHost").captureToImage()
        assertTrue(diffPixels(ltrAt25, disabledAt25) > 20)
    }

    @Test
    fun liveCaptionTextMovesHighlightWithoutShiftingTextAndSupportsRtlAndInvalidRanges() {
        val caption = mutableStateOf("Meet me by the river before sunset")
        val spokenRange = mutableStateOf<IntRange?>(null)
        val direction = mutableStateOf(LayoutDirection.Ltr)
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalLayoutDirection provides direction.value) {
                    Box(Modifier.width(220.dp).background(Color.White).padding(8.dp).testTag("captionHost")) {
                        LiveCaptionText(
                            caption = caption.value,
                            spokenRange = spokenRange.value,
                            modifier = Modifier.testTag("caption"),
                        )
                    }
                }
            }
        }
        compose.onNodeWithText(caption.value).assertExists()
        val plain = compose.onNodeWithTag("captionHost").captureToImage()
        val baseBounds = compose.onNodeWithTag("caption").fetchSemanticsNode().boundsInRoot

        // Highlight first word -> pixels change, text bounds stay identical.
        compose.runOnIdle { spokenRange.value = 0..3 }
        val word1 = compose.onNodeWithTag("captionHost").captureToImage()
        assertTrue(diffPixels(plain, word1) > 20)
        assertEquals(baseBounds, compose.onNodeWithTag("caption").fetchSemanticsNode().boundsInRoot)

        // Advance to a later word (or multi-line span) -> highlight moves, bounds stay identical.
        compose.runOnIdle { spokenRange.value = 15..26 }
        val wordLater = compose.onNodeWithTag("captionHost").captureToImage()
        assertTrue(diffPixels(word1, wordLater) > 20)
        assertEquals(baseBounds, compose.onNodeWithTag("caption").fetchSemanticsNode().boundsInRoot)

        // Out-of-bounds/stale range falls back to plain unhighlighted caption.
        compose.runOnIdle { spokenRange.value = 0..999 }
        assertEquals(0, diffPixels(plain, compose.onNodeWithTag("captionHost").captureToImage()))

        // RTL caption highlights cleanly.
        compose.runOnIdle {
            direction.value = LayoutDirection.Rtl
            caption.value = "مرحبا بكم في النهر"
            spokenRange.value = 0..4
        }
        compose.onNodeWithText("مرحبا بكم في النهر").assertIsDisplayed()
    }

    @Test
    fun taskTimelineSupportsAllStatusesCustomStepLabelsAndLocalizedDescriptions() {
        val tasks = mutableStateOf(
            listOf(
                TimelineTask("Préparer", TaskStatus.Complete, "Terminé"),
                TimelineTask("Téléverser", TaskStatus.Active, "En cours"),
                TimelineTask("Notifier", TaskStatus.Pending, "En attente"),
            )
        )
        val useCustomDescription = mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                AnimatablesMotion(false) {
                    TaskTimeline(
                        tasks = tasks.value,
                        stepLabel = { index -> "Étape ${index + 1}" },
                        taskContentDescription = if (useCustomDescription.value) {
                            { index, task -> "Étape ${index + 1}: ${task.name}, ${task.description}" }
                        } else null,
                    )
                }
            }
        }
        // Merged default semantics includes caller-localized name and description, not inner icon labels.
        compose.onNodeWithText("Préparer", substring = true).assertExists()
        compose.onNodeWithText("Téléverser", substring = true).assertExists()
        compose.onNodeWithText("Notifier", substring = true).assertExists()
        compose.onNodeWithContentDescription("Complete").assertDoesNotExist()
        compose.onNodeWithContentDescription("Loading").assertDoesNotExist()

        // Failure and recovery preserve completed stages.
        compose.runOnIdle {
            tasks.value = listOf(
                TimelineTask("Préparer", TaskStatus.Complete, "Terminé"),
                TimelineTask("Téléverser", TaskStatus.Failed, "Connexion interrompue"),
                TimelineTask("Notifier", TaskStatus.Pending, "En attente"),
            )
        }
        compose.onNodeWithText("Connexion interrompue", substring = true).assertExists()
        compose.onNodeWithContentDescription("Error").assertDoesNotExist()

        // Custom localized taskContentDescription exposes full step + name + status announcement.
        compose.runOnIdle { useCustomDescription.value = true }
        compose.onNodeWithContentDescription("Étape 1: Préparer, Terminé").assertExists()
        compose.onNodeWithContentDescription("Étape 2: Téléverser, Connexion interrompue").assertExists()
        compose.onNodeWithContentDescription("Étape 3: Notifier, En attente").assertExists()
    }

    @Test
    fun asyncActionButtonWidestLabelKeepsConstantWidthAcrossLocalizedStates() {
        val state = mutableStateOf(AsyncActionState.Idle)
        var clicks = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme {
                AsyncActionButton(
                    state = state.value,
                    onClick = { clicks++ },
                    label = "OK",
                    modifier = Modifier.testTag("widest"),
                    workingLabel = "Synchronisation des modifications…",
                    successLabel = "Fait",
                    errorLabel = "Réessayer",
                    widthPolicy = ActionButtonWidth.WidestLabel,
                )
            }
        }
        val idleBounds = compose.onNodeWithTag("widest").fetchSemanticsNode().boundsInRoot
        for (next in listOf(
            AsyncActionState.Working,
            AsyncActionState.Error,
            AsyncActionState.Success,
            AsyncActionState.Idle,
        )) {
            compose.runOnIdle { state.value = next }
            compose.mainClock.advanceTimeBy(400)
            val currentBounds = compose.onNodeWithTag("widest").fetchSemanticsNode().boundsInRoot
            assertEquals(idleBounds.width, currentBounds.width, 1f)
            compose.onNodeWithTag("widest").performClick()
        }
        compose.runOnIdle { assertEquals(4, clicks) }
    }

    @Test
    fun streamingTextAnnotatedStringPreservesSpansAppendsWithoutRestartingAndSupportsRtl() {
        val summary = mutableStateOf(
            buildAnnotatedString {
                append("Arrived in ")
                withStyle(SpanStyle(color = Color.Red, fontWeight = FontWeight.Bold)) {
                    append("Lisbon")
                }
            }
        )
        val streamKey = mutableIntStateOf(1)
        val motion = mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme {
                AnimatablesMotion(motion.value) {
                    Column(Modifier.width(260.dp).background(Color.White).padding(8.dp)) {
                        StreamingText(
                            text = summary.value,
                            modifier = Modifier.fillMaxWidth().testTag("styled"),
                            streamKey = streamKey.intValue,
                        )
                        StreamingText(
                            text = summary.value.text,
                            modifier = Modifier.fillMaxWidth().testTag("plain"),
                            streamKey = streamKey.intValue,
                            animate = false,
                        )
                    }
                }
            }
        }
        compose.onNodeWithTag("styled").assertTextEquals("Arrived in Lisbon")
        compose.onNodeWithTag("plain").assertTextEquals("Arrived in Lisbon")
        compose.mainClock.advanceTimeBy(1200)
        val settledFirst = compose.onNodeWithTag("styled").captureToImage()
        val plainFirst = compose.onNodeWithTag("plain").captureToImage()
        // Inline SpanStyle (red bold "Lisbon") renders visibly different from plain text.
        assertTrue(diffPixels(settledFirst, plainFirst) > 20)

        // Append more styled words; newly appended text fades in smoothly and settles.
        compose.runOnIdle {
            summary.value = buildAnnotatedString {
                append(summary.value)
                append(" before dusk.")
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("styled").assertTextEquals("Arrived in Lisbon before dusk.")
        compose.onNodeWithTag("plain").assertTextEquals("Arrived in Lisbon before dusk.")
        compose.mainClock.advanceTimeBy(80)
        val midAppend = compose.onNodeWithTag("styled").captureToImage()
        compose.mainClock.advanceTimeBy(1500)
        val settledAppend = compose.onNodeWithTag("styled").captureToImage()
        assertTrue(diffPixels(midAppend, settledAppend) > 10)

        // Disabled motion renders a fresh stream immediately.
        compose.runOnIdle {
            motion.value = false
            streamKey.intValue = 2
            summary.value = AnnotatedString("مرحبا بالعالم")
        }
        compose.mainClock.advanceTimeBy(16)
        compose.onNodeWithTag("styled").assertTextEquals("مرحبا بالعالم")
        compose.onNodeWithTag("plain").assertTextEquals("مرحبا بالعالم")
    }

    @Test
    fun expandableTextRejectsNonPositiveCollapsedLines() {
        assertThrowsIae { ExpandableText("Text", false, {}, collapsedLines = 0) }
    }

    @Test
    fun staggeredContentRejectsNegativeCount() {
        assertThrowsIae { StaggeredContent(count = -1) {} }
    }

    @Test
    fun animatedNumberRejectsNonFiniteValue() {
        assertThrowsIae { AnimatedNumber(Float.NaN) }
    }

    @Test
    fun animatedPageIndicatorRejectsOutOfRangeIndex() {
        assertThrowsIae { AnimatedPageIndicator(current = 3, count = 3, label = "Page") }
    }

    @Test
    fun animatedStepIndicatorRejectsNegativeIndex() {
        assertThrowsIae { AnimatedStepIndicator(current = -1, count = 3, label = "Step") }
    }

    private fun assertThrowsIae(content: @androidx.compose.runtime.Composable () -> Unit) {
        try {
            compose.setContent { MaterialTheme { content() } }
            fail("Expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }
}

private fun diffPixels(first: ImageBitmap, second: ImageBitmap): Int {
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
