package com.singleoriginapps.animatables.samples

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.singleoriginapps.animatables.RefreshableContent
import kotlinx.coroutines.delay

/** Shared catalog fixture: the selection remains interactive during refresh and recovery. */
@Composable
internal fun RefreshSample(
    refreshKey: Int = 0,
    title: String = "Saved places",
    savedSubtitle: String = "Showing saved places",
    updatedSubtitle: String = "Updated just now",
    refreshingLabel: String = "Checking for updates…",
    retryLabel: String = "Retry",
    offlineError: String = "You’re offline. Saved places are still available.",
    refreshActionLabel: String = "Refresh",
    cancelActionLabel: String = "Cancel refresh",
    tryOfflineLabel: String = "Try offline",
    emptyLabel: String = "No saved places",
    places: List<Triple<String, String, String>> = listOf(
        Triple("Kyoto", "Exploring Kyoto", "14 saved spots · Arashiyama, Gion"),
        Triple("Lisbon", "Exploring Lisbon", "9 saved spots · Alfama, Chiado"),
        Triple("Copenhagen", "Exploring Copenhagen", "11 saved spots · Nyhavn, Nørrebro"),
    ),
) {
    var loading by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var offline by rememberSaveable { mutableStateOf(false) }
    var updates by rememberSaveable { mutableIntStateOf(0) }
    var appliedKey by rememberSaveable { mutableIntStateOf(refreshKey) }
    LaunchedEffect(refreshKey) {
        if (appliedKey != refreshKey) {
            appliedKey = refreshKey
            offline = false
            loading = true
        }
    }
    LaunchedEffect(loading) {
        if (loading) {
            delay(1400)
            if (offline) error = offlineError
            else {
                error = null
                updates++
            }
            loading = false
        }
    }
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    val cardColor = if (colors.surface.luminance() > 0.5f) {
        colors.surfaceContainerLowest
    } else {
        colors.surfaceContainer
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = type.titleMedium,
                color = colors.onSurface,
            )
            Text(
                text = if (updates > 0) updatedSubtitle else savedSubtitle,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = type.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        RefreshableContent(
            hasContent = places.isNotEmpty(),
            loading = loading,
            error = error,
            onRetry = {
                offline = false
                loading = true
            },
            refreshingLabel = refreshingLabel,
            retryLabel = retryLabel,
            placeholder = {},
            empty = {
                Text(
                    text = emptyLabel,
                    style = type.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            },
        ) {
            var selectedName by rememberSaveable { mutableStateOf(places.first().first) }
            val active = places.firstOrNull { it.first == selectedName } ?: places.first()
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    places.forEach { (place, _, _) ->
                        val isSelected = selectedName == place
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedName = place },
                            label = { Text(place) },
                            elevation = if (isSelected) FilterChipDefaults.filterChipElevation() else null,
                        )
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = cardColor,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = active.second,
                            style = type.titleSmall,
                            color = colors.onSurface,
                        )
                        Text(
                            text = active.third,
                            style = type.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = {
                if (loading) loading = false
                else {
                    offline = false
                    loading = true
                }
            }) {
                Text(if (loading) cancelActionLabel else refreshActionLabel)
            }
            TextButton(
                onClick = {
                    offline = true
                    loading = true
                },
                enabled = !loading,
            ) {
                Text(tryOfflineLabel)
            }
        }
    }
}
