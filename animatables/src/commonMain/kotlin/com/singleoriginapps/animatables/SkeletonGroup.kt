package com.singleoriginapps.animatables

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf

internal val LocalSkeletonPhase = compositionLocalOf<State<Float>?> { null }

/**
 * Shares one pulse across related [Skeleton] placeholders.
 *
 * Set [active] to `false` to pause the entire group. Place localized loading semantics on the
 * parent container.
 */
@Composable
public fun SkeletonGroup(active: Boolean = true, content: @Composable () -> Unit) {
    val phase = skeletonPhase(active)
    CompositionLocalProvider(LocalSkeletonPhase provides phase, content = content)
}
