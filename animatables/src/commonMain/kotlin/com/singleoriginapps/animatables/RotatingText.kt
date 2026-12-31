package com.singleoriginapps.animatables

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle

/**
 * Swaps caller-supplied localized [texts] at a caller-controlled [index], wrapping at either end.
 *
 * Advance [index] from a user action or a pausable host timer. Empty lists display empty text.
 * Unlike [TextStateSwap], this component does not set an accessibility live region.
 */
@Composable
public fun RotatingText(
    texts: List<String>,
    index: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
) {
    SwappingLabel(rotatingPhrase(texts, index), modifier, Unit, style, announce = false)
}

internal fun rotatingPhrase(texts: List<String>, index: Int): String =
    if (texts.isEmpty()) "" else texts[index.mod(texts.size)]
