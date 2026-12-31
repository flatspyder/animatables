package com.singleoriginapps.animatables

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle

/**
 * Swaps phrases at a caller-controlled index, wrapping at either end.
 *
 * Advance [index] from a user action or a pausable host timer. Empty lists display empty text.
 */
@Composable
public fun RotatingText(
    texts: List<String>,
    index: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
) {
    val phrase = if (texts.isEmpty()) "" else texts[index.mod(texts.size)]
    SwappingLabel(phrase, modifier, Unit, style, announce = false)
}
