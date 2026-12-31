package com.singleoriginapps.animatables.catalog

import android.os.Build
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.singleoriginapps.animatables.catalog.components.StatusBarScrollScrim
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class StatusBarScrollScrimTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun scrimDoesNotInterceptClicksAndMatchesStatusBarPlusFeatherHeight() {
        var clicks = 0
        compose.setContent {
            CatalogTheme {
                Box(Modifier.size(width = 240.dp, height = 160.dp)) {
                    Button(
                        onClick = { clicks++ },
                        modifier = Modifier.align(Alignment.TopCenter),
                    ) {
                        Text("Top action")
                    }
                    StatusBarScrollScrim(
                        scrollProgress = { 1f },
                        statusBars = WindowInsets(top = 32.dp),
                        featherHeight = 28.dp,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .testTag("scrim"),
                    )
                }
            }
        }
        compose.onNodeWithText("Top action").performClick()
        assertEquals(1, clicks)

        val scrimHeightPx = compose.onNodeWithTag("scrim").fetchSemanticsNode().boundsInRoot.height
        val expectedPx = with(compose.density) { (32.dp + 28.dp).toPx() }
        assertEquals(expectedPx, scrimHeightPx, 1f)
    }

    @Test
    fun scrimCollapsesWhenStatusBarInsetIsZero() {
        compose.setContent {
            CatalogTheme {
                Box(Modifier.size(width = 240.dp, height = 160.dp)) {
                    StatusBarScrollScrim(
                        scrollProgress = { 1f },
                        statusBars = WindowInsets(0, 0, 0, 0),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .testTag("scrim"),
                    )
                }
            }
        }
        val scrimHeightPx = compose.onNodeWithTag("scrim").fetchSemanticsNode().boundsInRoot.height
        assertEquals(0f, scrimHeightPx, 0.5f)
    }

    @Test
    fun scrimAppearsOnlyAfterScrolling() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val scrollState = ScrollState(0)
        lateinit var scrollTo: (Int) -> Unit
        compose.setContent {
            val scope = rememberCoroutineScope()
            scrollTo = { target -> scope.launch { scrollState.scrollTo(target) } }
            CatalogTheme {
                Box(
                    Modifier
                        .size(width = 160.dp, height = 200.dp)
                        .testTag("host")
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(600.dp)
                                .background(Color.Black)
                        )
                    }
                    StatusBarScrollScrim(
                        scrollState = scrollState,
                        color = Color.White,
                        statusBars = WindowInsets(top = 32.dp),
                        featherHeight = 28.dp,
                        fadeRange = 32.dp,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                }
            }
        }

        val atRestPixel = compose.onNodeWithTag("host").captureToImage().toPixelMap()[10, 10]
        assertTrue("Expected unscrimmed black at rest, got $atRestPixel", atRestPixel.red < 0.05f)

        val scrollPx = with(compose.density) { 48.dp.roundToPx() }
        compose.runOnIdle { scrollTo(scrollPx) }
        compose.waitForIdle()

        val scrolledMap = compose.onNodeWithTag("host").captureToImage().toPixelMap()
        val topPixel = scrolledMap[10, 4]
        val belowScrimY = with(compose.density) { 80.dp.roundToPx() }
        val belowPixel = scrolledMap[10, belowScrimY]
        assertTrue("Expected bright scrim near top when scrolled, got $topPixel", topPixel.red > 0.8f)
        assertTrue("Expected unscrimmed black below feather, got $belowPixel", belowPixel.red < 0.05f)
    }
}
