package com.singleoriginapps.animatables.catalog.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.singleoriginapps.animatables.catalog.components.CatalogTopBarToggles
import com.singleoriginapps.animatables.catalog.components.DemoCard
import com.singleoriginapps.animatables.catalog.components.OriginMark
import com.singleoriginapps.animatables.catalog.components.StatusBarScrollScrim
import com.singleoriginapps.animatables.catalog.components.SystemMotionLabel
import com.singleoriginapps.animatables.catalog.model.Collection
import com.singleoriginapps.animatables.catalog.model.demos
import com.singleoriginapps.animatables.catalog.rememberSystemAnimationScale

private val PageHorizontalPadding = 20.dp
private val GridGap = 16.dp
private val MinCardWidth = 320.dp
private const val MaxGridColumns = 6

@Composable
internal fun CatalogHomeScreen(
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    motion: Boolean,
    onMotionChange: (Boolean) -> Unit,
    steps: Map<String, Int> = emptyMap(),
    changeStep: (String, Int) -> Unit = { _, _ -> },
    onInspect: (String) -> Unit = {}
) {
    var filter by rememberSaveable { mutableStateOf(Collection.All) }
    val systemScale = rememberSystemAnimationScale()
    val filteredDemos = demos.filter { filter == Collection.All || it.group == filter }

    val gridState = rememberLazyGridState()
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues()
    val navigationBarPadding = WindowInsets.navigationBars.asPaddingValues()

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            ) {
                val columnCount = (
                    (maxWidth - PageHorizontalPadding * 2 + GridGap) / (MinCardWidth + GridGap)
                    ).toInt().coerceIn(1, MaxGridColumns)

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columnCount),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = statusBarPadding.calculateTopPadding() + 20.dp,
                        bottom = navigationBarPadding.calculateBottomPadding() + 20.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(GridGap),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(Modifier.padding(horizontal = PageHorizontalPadding)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OriginMark(Modifier.size(28.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "SINGLE ORIGIN",
                                    style = MaterialTheme.typography.labelLarge,
                                    letterSpacing = 2.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                CatalogTopBarToggles(
                                    dark = dark,
                                    onDarkChange = onDarkChange,
                                    motion = motion,
                                    onMotionChange = onMotionChange,
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                "THE COMPOSE MOTION LIBRARY",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 1.6.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Motion, made tangible.",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-1.5).sp
                                ),
                                modifier = Modifier.semantics { heading() }
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Play, interrupt and replay each transition.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (systemScale == 0f || !motion) {
                                Spacer(Modifier.height(8.dp))
                                if (!motion) {
                                    Text(
                                        "App motion off · Showing final states",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (systemScale == 0f) {
                                    SystemMotionLabel()
                                }
                            }
                            Spacer(Modifier.height(24.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "The collection",
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.semantics { heading() }
                                )
                                Text(
                                    if (filter == Collection.All) "${demos.size} examples" else "${filteredDemos.size} of ${demos.size} examples",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(
                                start = PageHorizontalPadding,
                                end = PageHorizontalPadding,
                            )
                        ) {
                            items(Collection.entries.size) { i ->
                                val item = Collection.entries[i]
                                FilterChip(
                                    selected = filter == item,
                                    onClick = { filter = item },
                                    label = { Text(item.title) }
                                )
                            }
                        }
                    }
                    itemsIndexed(
                        filteredDemos,
                        key = { _, it -> it.id }
                    ) { index, demo ->
                        val cardPadding = gridColumnHorizontalPadding(
                            column = index % columnCount,
                            columnCount = columnCount,
                            outer = PageHorizontalPadding,
                            gap = GridGap,
                        )
                        DemoCard(
                            demo = demo,
                            motion = motion,
                            step = steps[demo.id] ?: 0,
                            onStep = { changeStep(demo.id, it) },
                            onInspect = onInspect,
                            modifier = Modifier.padding(
                                start = cardPadding.start,
                                end = cardPadding.end
                            )
                        )
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(
                            Modifier.padding(
                                horizontal = PageHorizontalPadding,
                                vertical = 16.dp
                            )
                        ) {
                            Text("Motion with purpose.", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Theme tokens · Hoisted state · System animation scale\nsingleoriginapps.com",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            StatusBarScrollScrim(
                gridState = gridState,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

private data class HorizontalPadding(val start: Dp, val end: Dp)

private fun gridColumnHorizontalPadding(
    column: Int,
    columnCount: Int,
    outer: Dp,
    gap: Dp,
): HorizontalPadding {
    val totalPerColumn = (outer * 2 + gap * (columnCount - 1)) / columnCount
    val startStep = (gap - outer * 2) / columnCount
    val start = outer + startStep * column
    val end = totalPerColumn - start
    return HorizontalPadding(start, end)
}
