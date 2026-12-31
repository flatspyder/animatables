package com.singleoriginapps.animatables

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle

/** Where the currency symbol appears relative to the formatted numeric value. */
public enum class CurrencySymbolPlacement {
    /** Place the symbol before the digits, such as `$1,250.50` or `€1.250,50`. */
    Prefix,

    /** Place the symbol after the digits, such as `1 250,50 €` or `1,250.50 kr`. */
    Suffix,
}

/** How negative amounts are represented in [formatCurrency] and [AnimatedCurrency]. */
public enum class CurrencyNegativeStyle {
    /** Place the minus sign before both symbol and digits, such as `−$42.50` or `−42,50 €`. */
    SignBeforeSymbol,

    /**
     * Place the minus sign between a prefix symbol and the digits, such as `$−42.50`.
     * For [CurrencySymbolPlacement.Suffix], behaves identically to [SignBeforeSymbol].
     */
    SignAfterSymbol,

    /** Wrap the unsigned formatted currency amount in parentheses, such as `($42.50)`. */
    AccountingParentheses,
}

/**
 * Caller-supplied locale rules for [formatCurrency] and [AnimatedCurrency].
 *
 * Every symbol, separator, sign, and grouping rule is configurable so the library never hardcodes
 * a single locale convention. Set [secondaryGroupingSize] to `2` with [groupingSize] `3` for
 * Indian numbering (`₹12,34,567.89`), or set [groupingSeparator] to `null` to omit grouping.
 *
 * @throws IllegalArgumentException if [fractionDigits] is outside `0..9`, or if [groupingSize] or
 *   [secondaryGroupingSize] is not positive.
 */
@Immutable
public data class CurrencyFormat(
    val symbol: String = "$",
    val symbolPlacement: CurrencySymbolPlacement = CurrencySymbolPlacement.Prefix,
    val symbolSeparator: String = "",
    val fractionDigits: Int = 2,
    val decimalSeparator: Char = '.',
    val groupingSeparator: Char? = ',',
    val groupingSize: Int = 3,
    val secondaryGroupingSize: Int = groupingSize,
    val minusSign: String = "−",
    val negativeStyle: CurrencyNegativeStyle = CurrencyNegativeStyle.SignBeforeSymbol,
    val showPlusSign: Boolean = false,
    val plusSign: String = "+",
) {
    init {
        require(fractionDigits in 0..9) { "fractionDigits must be between 0 and 9" }
        require(groupingSize > 0) { "groupingSize must be positive" }
        require(secondaryGroupingSize > 0) { "secondaryGroupingSize must be positive" }
    }
}

/**
 * Formats exact [minorUnits] into a currency string without floating-point arithmetic.
 *
 * [minorUnits] represents the smallest unit of the currency according to
 * [CurrencyFormat.fractionDigits] (for example, `125050L` with `fractionDigits = 2` formats as
 * `"$1,250.50"`, and `1250L` with `fractionDigits = 0` formats as `"¥1,250"`). Zero (`0L`) is
 * always formatted unsigned. Supports the full [Long] range including [Long.MIN_VALUE].
 */
public fun formatCurrency(
    minorUnits: Long,
    format: CurrencyFormat = CurrencyFormat(),
): String {
    val negative = minorUnits < 0L
    val positive = minorUnits > 0L
    val magnitude: ULong = if (negative) 0UL - minorUnits.toULong() else minorUnits.toULong()
    val rawDigits = magnitude.toString()

    val integerDigits: String
    val fractionPart: String
    if (format.fractionDigits == 0) {
        integerDigits = rawDigits
        fractionPart = ""
    } else if (rawDigits.length <= format.fractionDigits) {
        integerDigits = "0"
        fractionPart = rawDigits.padStart(format.fractionDigits, '0')
    } else {
        val split = rawDigits.length - format.fractionDigits
        integerDigits = rawDigits.substring(0, split)
        fractionPart = rawDigits.substring(split)
    }

    val groupedInteger = groupIntegerDigits(
        digits = integerDigits,
        separator = format.groupingSeparator,
        primarySize = format.groupingSize,
        secondarySize = format.secondaryGroupingSize,
    )

    val numericBody = if (fractionPart.isEmpty()) {
        groupedInteger
    } else {
        "$groupedInteger${format.decimalSeparator}$fractionPart"
    }

    val sign = when {
        negative && format.negativeStyle != CurrencyNegativeStyle.AccountingParentheses -> format.minusSign
        positive && format.showPlusSign -> format.plusSign
        else -> ""
    }

    val prefixSymbol = if (format.symbolPlacement == CurrencySymbolPlacement.Prefix) {
        "${format.symbol}${format.symbolSeparator}"
    } else {
        ""
    }
    val suffixSymbol = if (format.symbolPlacement == CurrencySymbolPlacement.Suffix) {
        "${format.symbolSeparator}${format.symbol}"
    } else {
        ""
    }

    return when {
        negative && format.negativeStyle == CurrencyNegativeStyle.AccountingParentheses ->
            "($prefixSymbol$numericBody$suffixSymbol)"

        format.symbolPlacement == CurrencySymbolPlacement.Prefix &&
            format.negativeStyle == CurrencyNegativeStyle.SignAfterSymbol ->
            "$prefixSymbol$sign$numericBody"

        else -> "$sign$prefixSymbol$numericBody$suffixSymbol"
    }
}

/**
 * Formats and animates an exact currency amount in [minorUnits] with place-value continuity.
 *
 * Builds directly on [NumberPopIn] so unchanged place-value columns stay anchored while changed
 * digits roll in the numeric trend's direction without floating-point rounding or drift. Supply
 * exact [minorUnits] (such as cents for two-decimal currencies) together with a caller-configured
 * [format] for symbol, placement, separators, and negative style.
 *
 * Pass [contentDescription] to provide a custom localized spoken label from the formatted string
 * (for example, `"1,250 dollars and 50 cents"`); by default accessibility receives the complete
 * formatted currency string. App- and system-disabled motion presents the resting amount immediately.
 */
@Composable
public fun AnimatedCurrency(
    minorUnits: Long,
    modifier: Modifier = Modifier,
    format: CurrencyFormat = CurrencyFormat(),
    replayKey: Any = Unit,
    style: TextStyle = MaterialTheme.typography.displayMedium,
    anchor: NumberFlowAnchor = NumberFlowAnchor.Center,
    contentDescription: ((String) -> String)? = null,
) {
    val formatted = remember(minorUnits, format) { formatCurrency(minorUnits, format) }
    val accessibleLabel = contentDescription?.invoke(formatted)
    if (accessibleLabel != null) {
        Box(
            modifier = modifier.clearAndSetSemantics {
                this.contentDescription = accessibleLabel
            },
            contentAlignment = if (anchor == NumberFlowAnchor.Start) {
                Alignment.CenterStart
            } else {
                Alignment.Center
            },
            propagateMinConstraints = true,
        ) {
            NumberPopIn(
                value = formatted,
                replayKey = replayKey,
                style = style,
                decimalSeparator = format.decimalSeparator,
                anchor = anchor,
            )
        }
    } else {
        NumberPopIn(
            value = formatted,
            modifier = modifier,
            replayKey = replayKey,
            style = style,
            decimalSeparator = format.decimalSeparator,
            anchor = anchor,
        )
    }
}

private fun groupIntegerDigits(
    digits: String,
    separator: Char?,
    primarySize: Int,
    secondarySize: Int,
): String {
    if (separator == null || digits.length <= primarySize) return digits
    val reversed = StringBuilder(digits.length + digits.length / secondarySize)
    var remainingInGroup = primarySize
    var inPrimary = true
    for (index in digits.lastIndex downTo 0) {
        if (remainingInGroup == 0) {
            reversed.append(separator)
            remainingInGroup = if (inPrimary) {
                inPrimary = false
                secondarySize
            } else {
                secondarySize
            }
        }
        reversed.append(digits[index])
        remainingInGroup--
    }
    return reversed.reverse().toString()
}
