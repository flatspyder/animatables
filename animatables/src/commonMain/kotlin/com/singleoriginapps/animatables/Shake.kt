package com.singleoriginapps.animatables

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shakes a group of content together when [trigger] changes after initial composition.
 *
 * Increment a counter on each rejected attempt. Keep the error message readable at rest.
 * [amplitude] sets the maximum horizontal displacement. Motion opt-out leaves content still.
 * Use [Modifier.shake] to apply the same feedback directly to a single element.
 */
@Composable
public fun Shake(
    trigger: Any,
    modifier: Modifier = Modifier,
    amplitude: Dp = 6.dp,
    content: @Composable () -> Unit,
) {
    Box(modifier.shake(trigger, amplitude), propagateMinConstraints = true) { content() }
}
