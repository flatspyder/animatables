package com.singleoriginapps.animatables

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

class CandidatesTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun textHighlightSweepsWithoutShiftingLayoutAndSettlesToStaticState() {
        compose.mainClock.autoAdvance = false
        val sentence = "Take the morning express to Kyoto and walk beside the quiet canal."
        val query = mutableStateOf("morning express")
        val highlighted = mutableStateOf(true)
        val motion = mutableStateOf(true)

        compose.setContent {
            CandidateStage {
                AnimatablesMotion(motion.value) {
                    TextHighlight(
                        text = sentence,
                        highlight = query.value,
                        modifier = Modifier.width(240.dp).testTag("highlight"),
                        highlighted = highlighted.value,
                        highlightColor = Color(0xFFFFE082),
                        highlightedContentColor = Color(0xFF1E221F),
                    )
                }
            }
        }

        val initialBounds = compose.onNodeWithTag("highlight").getUnclippedBoundsInRoot()
        compose.mainClock.advanceTimeBy(48)
        val midSweep = compose.onNodeWithTag("stage").captureToImage()
        compose.mainClock.advanceTimeBy(1200)
        val settled = compose.onNodeWithTag("stage").captureToImage()
        val settledBounds = compose.onNodeWithTag("highlight").getUnclippedBoundsInRoot()

        assertEquals(initialBounds, settledBounds)
        assertTrue("Marker highlight should visibly sweep in", pixelDifference(midSweep, settled) > 20)
        compose.onNodeWithText(sentence).assertExists()

        // Settled animated highlight must match static reduced-motion rendering exactly.
        compose.runOnIdle { motion.value = false }
        compose.mainClock.advanceTimeBy(32)
        assertEquals(
            0,
            pixelDifference(settled, compose.onNodeWithTag("stage").captureToImage()),
        )

        // Retracting highlight clears marker pixels cleanly.
        compose.runOnIdle { highlighted.value = false }
        compose.mainClock.advanceTimeBy(32)
        val retracted = compose.onNodeWithTag("stage").captureToImage()
        assertTrue("Retracted state must differ from highlighted state", pixelDifference(settled, retracted) > 50)
    }

    @Test
    fun textHighlightSupportsRtlAndCustomContentDescription() {
        compose.mainClock.autoAdvance = false
        val arabic = "القطار السريع إلى كيوتو"
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                CandidateStage {
                    AnimatablesMotion(false) {
                        TextHighlight(
                            text = arabic,
                            highlight = "السريع",
                            modifier = Modifier.width(240.dp).testTag("rtl-highlight"),
                            highlightColor = Color(0xFFFFE082),
                            highlightedContentColor = Color.Black,
                            contentDescription = "Highlighted Arabic phrase",
                        )
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(32)
        compose.onNodeWithContentDescription("Highlighted Arabic phrase").assertExists()
        val image = compose.onNodeWithTag("stage").captureToImage()
        assertTrue("RTL highlight must paint marker pixels", hasColorNear(image, Color(0xFFFFE082)))
    }

    @Test
    fun animatedCurrencyFormatsExactUnitsAndRespectsAccessibleLabelOverride() {
        compose.mainClock.autoAdvance = false
        val minorUnits = mutableStateOf(124900L)
        val motion = mutableStateOf(true)
        val eurFormat = CurrencyFormat(
            symbol = "€",
            symbolPlacement = CurrencySymbolPlacement.Suffix,
            symbolSeparator = "\u00A0",
            decimalSeparator = ',',
            groupingSeparator = '\u202F',
        )
        compose.setContent {
            CandidateStage {
                AnimatablesMotion(motion.value) {
                    AnimatedCurrency(
                        minorUnits = minorUnits.value,
                        modifier = Modifier.fillMaxWidth().testTag("currency"),
                        format = eurFormat,
                        contentDescription = { formatted -> "Total $formatted" },
                    )
                }
            }
        }
        compose.mainClock.advanceTimeBy(1600)
        compose.onAllNodesWithContentDescription("Total 1\u202F249,00\u00A0€").assertCountEquals(1)

        compose.runOnIdle { minorUnits.value = -4275L }
        compose.mainClock.advanceTimeBy(1600)
        val settled = compose.onNodeWithTag("stage").captureToImage()
        compose.onAllNodesWithContentDescription("Total −42,75\u00A0€").assertCountEquals(1)

        compose.runOnIdle { motion.value = false }
        compose.mainClock.advanceTimeBy(32)
        assertEquals(0, pixelDifference(settled, compose.onNodeWithTag("stage").captureToImage()))
    }

    @Test
    fun animatedDeltaConveysDirectionWithDistinctGlyphsAndLocalizedSemantics() {
        compose.mainClock.autoAdvance = false
        val direction = mutableStateOf(DeltaDirection.Positive)
        val value = mutableStateOf("4.2%")
        val description = mutableStateOf("Up 4.2 percent")
        val motion = mutableStateOf(true)

        compose.setContent {
            CandidateStage {
                AnimatablesMotion(motion.value) {
                    AnimatedDelta(
                        text = value.value,
                        direction = direction.value,
                        modifier = Modifier.testTag("delta"),
                        contentDescription = description.value,
                        prefix = when (direction.value) {
                            DeltaDirection.Positive -> "+"
                            DeltaDirection.Negative -> "−"
                            DeltaDirection.Neutral -> null
                        },
                        // Use identical colors to verify glyphs & prefix distinguish direction alone.
                        positiveContainerColor = Color(0xFFE0E0E0),
                        positiveContentColor = Color.Black,
                        negativeContainerColor = Color(0xFFE0E0E0),
                        negativeContentColor = Color.Black,
                        neutralContainerColor = Color(0xFFE0E0E0),
                        neutralContentColor = Color.Black,
                    )
                }
            }
        }

        compose.mainClock.advanceTimeBy(1000)
        val positiveImage = compose.onNodeWithTag("stage").captureToImage()
        compose.onNodeWithContentDescription("Up 4.2 percent").assertExists()

        compose.runOnIdle {
            direction.value = DeltaDirection.Negative
            value.value = "4.2%"
            description.value = "Down 4.2 percent"
        }
        compose.mainClock.advanceTimeBy(1000)
        val negativeImage = compose.onNodeWithTag("stage").captureToImage()
        compose.onNodeWithContentDescription("Down 4.2 percent").assertExists()
        assertTrue(
            "Positive and negative states must differ visually even with identical colors",
            pixelDifference(positiveImage, negativeImage) > 25,
        )

        compose.runOnIdle {
            direction.value = DeltaDirection.Neutral
            value.value = "0.0%"
            description.value = "Unchanged"
        }
        compose.mainClock.advanceTimeBy(1000)
        val neutralImage = compose.onNodeWithTag("stage").captureToImage()
        compose.onNodeWithContentDescription("Unchanged").assertExists()
        assertTrue(
            "Neutral state must differ visually from negative state",
            pixelDifference(negativeImage, neutralImage) > 25,
        )

        compose.runOnIdle { motion.value = false }
        compose.mainClock.advanceTimeBy(32)
        assertEquals(0, pixelDifference(neutralImage, compose.onNodeWithTag("stage").captureToImage()))
    }

    @Test
    fun animatedSparklineRevealsMorphsAndMirrorsInRtl() {
        compose.mainClock.autoAdvance = false
        val samples = mutableStateOf(listOf(10f, 12f, 18f, 25f, 40f))
        val rtl = mutableStateOf(false)
        val motion = mutableStateOf(true)

        compose.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (rtl.value) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                CandidateStage {
                    AnimatablesMotion(motion.value) {
                        AnimatedSparkline(
                            values = samples.value,
                            contentDescription = "Weekly trend rising",
                            modifier = Modifier.size(180.dp, 56.dp).testTag("sparkline"),
                            lineColor = Color(0xFF1B5E20),
                        )
                    }
                }
            }
        }

        compose.mainClock.advanceTimeBy(48)
        val midReveal = compose.onNodeWithTag("stage").captureToImage()
        compose.mainClock.advanceTimeBy(1200)
        val ltrSettled = compose.onNodeWithTag("stage").captureToImage()
        assertTrue("Sparkline should visibly animate its reveal", pixelDifference(midReveal, ltrSettled) > 20)
        compose.onNodeWithContentDescription("Weekly trend rising").assertExists()

        // Updating to a different-length series morphs cleanly and settles to exact static image.
        compose.runOnIdle { samples.value = listOf(40f, 32f, 28f, 15f, 12f, 9f, 5f) }
        compose.mainClock.advanceTimeBy(1200)
        val morphed = compose.onNodeWithTag("stage").captureToImage()
        assertTrue("Updated sparkline series must visually change", pixelDifference(ltrSettled, morphed) > 50)

        compose.runOnIdle { motion.value = false }
        compose.mainClock.advanceTimeBy(32)
        val staticLtr = compose.onNodeWithTag("stage").captureToImage()
        assertEquals(0, pixelDifference(morphed, staticLtr))

        // RTL layout mirrors the monotonic descending curve horizontally.
        compose.runOnIdle { rtl.value = true }
        compose.mainClock.advanceTimeBy(32)
        val staticRtl = compose.onNodeWithTag("stage").captureToImage()
        assertTrue("RTL sparkline must mirror the series", pixelDifference(staticLtr, staticRtl) > 50)
    }

    @Test
    fun animatedSparklineHandlesEmptySingleAndNonFiniteSeriesGracefully() {
        compose.mainClock.autoAdvance = false
        val samples = mutableStateOf<List<Float>>(emptyList())
        compose.setContent {
            CandidateStage {
                AnimatablesMotion(false) {
                    AnimatedSparkline(
                        values = samples.value,
                        contentDescription = "Trend baseline",
                        modifier = Modifier.size(160.dp, 48.dp).testTag("edge-sparkline"),
                    )
                }
            }
        }
        compose.mainClock.advanceTimeBy(32)
        compose.onNodeWithContentDescription("Trend baseline").assertExists()

        compose.runOnIdle { samples.value = listOf(Float.NaN, 12f, Float.POSITIVE_INFINITY) }
        compose.mainClock.advanceTimeBy(32)
        compose.onNodeWithTag("edge-sparkline").assertExists()
    }
}

class CandidatesZeroScaleTest {
    @get:Rule
    val compose = createComposeRule(
        ComposeUiTestConfig(
            effectContext = object : MotionDurationScale {
                override val scaleFactor: Float = 0f
            },
        ),
    )

    @Test
    fun zeroDurationScaleRendersAllFourCandidatesImmediatelyAtRest() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme {
                Box(
                    Modifier
                        .size(320.dp, 260.dp)
                        .background(Color.White)
                        .padding(12.dp)
                        .testTag("zero-stage"),
                ) {
                    Column {
                        TextHighlight(
                            text = "Morning express to Kyoto",
                            highlight = "Kyoto",
                            highlightColor = Color(0xFFFFE082),
                            highlightedContentColor = Color.Black,
                        )
                        AnimatedCurrency(
                            minorUnits = 125050L,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        AnimatedDelta(
                            text = "4.2%",
                            direction = DeltaDirection.Positive,
                            prefix = "+",
                            contentDescription = "Up 4.2 percent",
                        )
                        AnimatedSparkline(
                            values = listOf(10f, 18f, 14f, 26f, 32f),
                            contentDescription = "Rising trend",
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        )
                    }
                }
            }
        }

        compose.mainClock.advanceTimeBy(32)
        val firstFrame = compose.onNodeWithTag("zero-stage").captureToImage()
        compose.mainClock.advanceTimeBy(1600)
        val laterFrame = compose.onNodeWithTag("zero-stage").captureToImage()

        assertEquals(
            "Zero duration scale must render resting frames immediately",
            0,
            pixelDifference(firstFrame, laterFrame),
        )
        compose.onNodeWithText("Morning express to Kyoto").assertExists()
        compose.onNodeWithContentDescription("$1,250.50").assertExists()
        compose.onNodeWithContentDescription("Up 4.2 percent").assertExists()
        compose.onNodeWithContentDescription("Rising trend").assertExists()
    }
}

@Composable
private fun CandidateStage(content: @Composable () -> Unit) {
    MaterialTheme {
        Box(
            Modifier
                .size(300.dp, 120.dp)
                .background(Color.White)
                .padding(8.dp)
                .testTag("stage"),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

private fun pixelDifference(first: ImageBitmap, second: ImageBitmap): Int {
    assertEquals(first.width, second.width)
    assertEquals(first.height, second.height)
    val a = first.toPixelMap()
    val b = second.toPixelMap()
    var changed = 0
    for (y in 0 until first.height) {
        for (x in 0 until first.width) {
            val one = a[x, y]
            val two = b[x, y]
            if (abs(one.red - two.red) + abs(one.green - two.green) + abs(one.blue - two.blue) > 0.025f) {
                changed++
            }
        }
    }
    return changed
}

private fun hasColorNear(image: ImageBitmap, target: Color): Boolean {
    val map = image.toPixelMap()
    for (y in 0 until image.height) {
        for (x in 0 until image.width) {
            val px = map[x, y]
            if (abs(px.red - target.red) + abs(px.green - target.green) + abs(px.blue - target.blue) < 0.15f) {
                return true
            }
        }
    }
    return false
}
