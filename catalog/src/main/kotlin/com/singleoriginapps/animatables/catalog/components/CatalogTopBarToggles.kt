package com.singleoriginapps.animatables.catalog.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.singleoriginapps.animatables.catalog.CatalogTheme
import com.singleoriginapps.animatables.samples.MaterialSymbols

@Composable
internal fun CatalogTopBarToggles(
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    motion: Boolean,
    onMotionChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val toggleColors = IconButtonDefaults.iconToggleButtonColors(
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContentColor = MaterialTheme.colorScheme.primary,
    )
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        IconToggleButton(
            checked = motion,
            onCheckedChange = onMotionChange,
            colors = toggleColors,
        ) {
            Icon(
                imageVector = if (motion) {
                    MaterialSymbols.MotionPhotosOn
                } else {
                    MaterialSymbols.MotionPhotosOff
                },
                contentDescription = "Library animations",
            )
        }
        IconToggleButton(
            checked = dark,
            onCheckedChange = onDarkChange,
            colors = toggleColors,
        ) {
            Icon(
                imageVector = if (dark) MaterialSymbols.LightMode else MaterialSymbols.DarkMode,
                contentDescription = "Dark theme",
            )
        }
    }
}

@Preview(name = "Top Bar Toggles · Light", showBackground = true)
@Composable
private fun CatalogTopBarTogglesLightPreview() {
    CatalogTheme {
        Surface {
            CatalogTopBarToggles(
                dark = false,
                onDarkChange = {},
                motion = true,
                onMotionChange = {},
                modifier = Modifier.padding(8.dp),
            )
        }
    }
}

@Preview(name = "Top Bar Toggles · Dark", showBackground = true)
@Composable
private fun CatalogTopBarTogglesDarkPreview() {
    CatalogTheme(dark = true) {
        Surface {
            CatalogTopBarToggles(
                dark = true,
                onDarkChange = {},
                motion = false,
                onMotionChange = {},
                modifier = Modifier.padding(8.dp),
            )
        }
    }
}
