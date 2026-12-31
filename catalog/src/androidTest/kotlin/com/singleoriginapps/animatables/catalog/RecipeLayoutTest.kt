package com.singleoriginapps.animatables.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.singleoriginapps.animatables.AnimatablesMotion
import com.singleoriginapps.animatables.catalog.components.DemoStage
import com.singleoriginapps.animatables.catalog.model.demos
import com.singleoriginapps.animatables.samples.AccountOverview
import com.singleoriginapps.animatables.samples.EverydaySample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RecipeLayoutTest {
    @get:Rule val compose = createComposeRule()

    private val step = mutableIntStateOf(0)
    private fun show(id: String) {
        val demo = demos.single { it.id == id }
        compose.setContent {
            CatalogTheme {
                AnimatablesMotion(false) {
                    Box(Modifier.width(300.dp)) {
                        DemoStage(demo, step.intValue, { step.intValue = it }, motion = false)
                    }
                }
            }
        }
    }

    private fun bounds(text: String) =
        compose.onNodeWithText(text).assertIsDisplayed().fetchSemanticsNode().boundsInRoot

    @Test
    fun waveformSeekSurvivesRecreation() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            CatalogTheme { EverydaySample("PlaybackWaveform", 0, onStep = {}) }
        }
        val slider = compose.onNodeWithContentDescription("Playback position")
        slider.performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(.8f)) }
        restoration.emulateSavedInstanceStateRestore()
        val saved = slider.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current
        assertEquals(.8f, saved, .001f)
    }

    @Test
    fun inboxAndSubjectStayAnchoredThroughRetry() {
        show("RefreshInbox")
        val heading = bounds("Inbox")
        val subject = bounds("Travel receipt · Lisbon")
        for (stage in 1..4) {
            if (stage == 3) compose.onNodeWithText("Retry").performClick()
            else compose.runOnIdle { step.intValue = stage }
            assertEquals(heading, bounds("Inbox"))
            assertEquals(subject, bounds("Travel receipt · Lisbon"))
            val notice = when (stage) {
                2 -> "Couldn’t sync inbox"
                4 -> "Updated just now"
                else -> "Refreshing"
            }
            assertEquals(heading.left, bounds(notice).left, 1f)
        }
        bounds("3 unread messages")
    }

    @Test
    fun rtlRefreshKeepsTheReadingPositionDuringTransitions() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CatalogTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(Modifier.width(260.dp)) {
                        EverydaySample("RefreshInbox", step.intValue, onStep = { step.intValue = it })
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(700)
        val title = bounds("Inbox")
        val subject = bounds("Travel receipt · Lisbon")
        for (stage in 1..4) {
            compose.runOnIdle { step.intValue = stage }
            repeat(6) {
                compose.mainClock.advanceTimeBy(48)
                assertEquals(title, bounds("Inbox"))
                assertEquals(subject, bounds("Travel receipt · Lisbon"))
            }
            compose.mainClock.advanceTimeBy(700)
            if (stage == 2) assertEquals(title.right, bounds("Couldn’t sync inbox").right, 1f)
        }
    }

    @Test
    fun summaryReservesFinalWrappedParagraph() {
        show("StreamSummary")
        val heading = bounds("Trip summary")
        val action = bounds("Append text").center
        listOf("Append text", "Finish summary", "Start over").forEach { label ->
            assertEquals(heading, bounds("Trip summary"))
            assertEquals(action, bounds(label).center)
            compose.onNodeWithText(label).performClick()
        }
        assertEquals(heading, bounds("Trip summary"))
    }

    @Test
    fun saveAndSimulationUseOneStep() {
        show("SaveDraft")
        for ((index, label) in listOf("Save draft", "Simulate failure", "Retry save", "Finish saving", "New draft").withIndex()) {
            compose.onNodeWithText(label).performClick()
            compose.runOnIdle { assertEquals((index + 1) % 5, step.intValue) }
        }
    }

    @Test
    fun pendingCountKeepsItsHeightAndAlignsWithTheLabel() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.3f)) {
                CatalogTheme {
                    AnimatablesMotion(false) {
                        Box(Modifier.width(230.dp)) {
                            AccountOverview("$1,045.50", step.intValue)
                        }
                    }
                }
            }
        }
        val heights = listOf(9, 10, 123).map { count ->
            compose.runOnIdle { step.intValue = count }
            val badge = compose.onNodeWithContentDescription(count.toString(), useUnmergedTree = true)
                .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val label = compose.onNodeWithText("Pending transfers", useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot
            assertTrue(badge.left > label.right)
            assertEquals(label.center.y, badge.center.y, 1f)
            badge.height
        }
        assertEquals(1, heights.distinct().size)
    }
}
