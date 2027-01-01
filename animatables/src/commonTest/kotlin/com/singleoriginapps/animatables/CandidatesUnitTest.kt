package com.singleoriginapps.animatables

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CandidatesUnitTest {
    @Test
    fun findHighlightRangesMatchesExactCaseInsensitiveAndUnicodeSubstrings() {
        assertEquals(emptyList(), findHighlightRanges("", "kyoto"))
        assertEquals(emptyList(), findHighlightRanges("Kyoto", ""))
        assertEquals(emptyList(), findHighlightRanges("Kyoto", "Tokyo"))

        assertEquals(
            listOf(0..4, 10..14),
            findHighlightRanges("Kyoto and kyoto", "kyoto", ignoreCase = true),
        )
        assertEquals(
            listOf(10..14),
            findHighlightRanges("Kyoto and kyoto", "kyoto", ignoreCase = false),
        )
        // Non-overlapping matches consume full match width before advancing.
        assertEquals(
            listOf(0..1),
            findHighlightRanges("aaa", "aa"),
        )
        // RTL Arabic substring matching preserves exact UTF-16 ranges.
        val arabic = "القطار السريع إلى كيوتو"
        val query = "السريع"
        val expectedStart = arabic.indexOf(query)
        assertEquals(
            listOf(expectedStart..(expectedStart + query.length - 1)),
            findHighlightRanges(arabic, query),
        )
    }

    @Test
    fun normalizeHighlightRangesClampsDropsAndMergesRanges() {
        assertEquals(emptyList(), normalizeHighlightRanges(0, listOf(0..2)))
        assertEquals(emptyList(), normalizeHighlightRanges(10, emptyList()))
        assertEquals(emptyList(), normalizeHighlightRanges(10, listOf(5..2, -4..-1, 10..15)))

        assertEquals(
            listOf(0..3, 6..9),
            normalizeHighlightRanges(10, listOf(6..15, -2..2, 1..3)),
        )
        // Adjacent ranges merge cleanly so rounded caps do not collide.
        assertEquals(
            listOf(1..5),
            normalizeHighlightRanges(10, listOf(4..5, 1..3)),
        )
    }

    @Test
    fun formatCurrencyHandlesExactMinorUnitsWithoutFloatDrift() {
        assertEquals("$0.00", formatCurrency(0L))
        assertEquals("$0.05", formatCurrency(5L))
        assertEquals("$0.50", formatCurrency(50L))
        assertEquals("$1,250.50", formatCurrency(125050L))
        assertEquals("$1,000,000.01", formatCurrency(100000001L))
        assertEquals("−$42.75", formatCurrency(-4275L))
        // Full Long range including Long.MIN_VALUE must never overflow.
        assertEquals("−$92,233,720,368,547,758.08", formatCurrency(Long.MIN_VALUE))
        assertEquals("$92,233,720,368,547,758.07", formatCurrency(Long.MAX_VALUE))
    }

    @Test
    fun formatCurrencySupportsLocalesPlacementSeparatorsAndNegativeStyles() {
        val eurSuffix = CurrencyFormat(
            symbol = "€",
            symbolPlacement = CurrencySymbolPlacement.Suffix,
            symbolSeparator = "\u00A0",
            decimalSeparator = ',',
            groupingSeparator = '\u202F',
        )
        assertEquals("1\u202F250,50\u00A0€", formatCurrency(125050L, eurSuffix))
        assertEquals("−1\u202F250,50\u00A0€", formatCurrency(-125050L, eurSuffix))
        assertEquals(
            "(1\u202F250,50\u00A0€)",
            formatCurrency(
                -125050L,
                eurSuffix.copy(negativeStyle = CurrencyNegativeStyle.AccountingParentheses),
            ),
        )

        val jpy = CurrencyFormat(symbol = "¥", fractionDigits = 0)
        assertEquals("¥1,250", formatCurrency(1250L, jpy))
        assertEquals("¥0", formatCurrency(0L, jpy))

        val kwd = CurrencyFormat(
            symbol = "د.ك",
            symbolPlacement = CurrencySymbolPlacement.Suffix,
            symbolSeparator = "\u00A0",
            fractionDigits = 3,
        )
        assertEquals("12.005\u00A0د.ك", formatCurrency(12005L, kwd))

        val inr = CurrencyFormat(
            symbol = "₹",
            groupingSize = 3,
            secondaryGroupingSize = 2,
        )
        assertEquals("₹12,34,567.89", formatCurrency(123456789L, inr))

        val signAfterSymbol = CurrencyFormat(
            negativeStyle = CurrencyNegativeStyle.SignAfterSymbol,
            showPlusSign = true,
        )
        assertEquals("$−12.34", formatCurrency(-1234L, signAfterSymbol))
        assertEquals("$+12.34", formatCurrency(1234L, signAfterSymbol))
        assertEquals("$0.00", formatCurrency(0L, signAfterSymbol))

        val accounting = CurrencyFormat(
            negativeStyle = CurrencyNegativeStyle.AccountingParentheses,
            groupingSeparator = null,
        )
        assertEquals("($1250.50)", formatCurrency(-125050L, accounting))
        assertEquals("$1250.50", formatCurrency(125050L, accounting))
    }

    @Test
    fun currencyFormatValidatesArguments() {
        assertFailsWith<IllegalArgumentException> { CurrencyFormat(fractionDigits = -1) }
        assertFailsWith<IllegalArgumentException> { CurrencyFormat(fractionDigits = 10) }
        assertFailsWith<IllegalArgumentException> { CurrencyFormat(groupingSize = 0) }
        assertFailsWith<IllegalArgumentException> { CurrencyFormat(secondaryGroupingSize = 0) }
    }

    @Test
    fun deltaDisplayTextCombinesOptionalPrefixCleanly() {
        assertEquals("4.2%", formatDeltaDisplayText(null, "4.2%"))
        assertEquals("4.2%", formatDeltaDisplayText("", "4.2%"))
        assertEquals("+4.2%", formatDeltaDisplayText("+", "4.2%"))
        assertEquals("−1.8%", formatDeltaDisplayText("−", "1.8%"))
        assertEquals(3, DeltaDirection.entries.size)
    }

    @Test
    fun sparklineNormalizationHandlesEdgeCasesAndNonFiniteInput() {
        assertEquals(emptyList(), normalizeSparklineValues(emptyList()))
        assertEquals(
            emptyList(),
            normalizeSparklineValues(listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)),
        )
        assertEquals(listOf(0.5f), normalizeSparklineValues(listOf(42f)))
        assertEquals(
            listOf(0f, .5f, 1f),
            normalizeSparklineValues(listOf(-Float.MAX_VALUE, 0f, Float.MAX_VALUE)),
        )
        assertEquals(listOf(0.5f, 0.5f, 0.5f), normalizeSparklineValues(listOf(7f, 7f, 7f)))
        assertEquals(
            listOf(0f, 0.5f, 1f),
            normalizeSparklineValues(listOf(-10f, Float.NaN, 0f, Float.POSITIVE_INFINITY, 10f)),
        )
    }

    @Test
    fun sparklineSubdivisionPreservesTheCubicAndSharesTheFrameBuffer() {
        val source = SparklineCurve(listOf(0f, 1f))
        val split = source.expanded(2)
        assertEquals(listOf(0f, .25f, .375f, .5f, .625f, .75f, 1f), split.x.toList())
        assertEquals(listOf(0f, 0f, .25f, .5f, .75f, 1f, 1f), split.y.toList())
        val target = SparklineCurve(listOf(1f, .5f, 0f))
        val morph = SparklineMorph(source, target)
        val frame = morph.at(.5f)
        assertTrue(frame === morph.at(.6f))
        assertTrue(morph.at(1f) === target)
        assertEquals(0f, morph.at(Float.NaN).y.first())
    }

    @Test
    fun springOvershootSurvivesLengthChangesAndStaysWithinThePlot() {
        val morph = SparklineMorph(SparklineCurve(listOf(1f, 0f, 0f)), SparklineCurve(listOf(0f, 1f)))
        val frame = morph.at(1.05f)
        assertEquals(-.05f, frame.y.first(), 1e-4f)
        assertEquals(1.05f, frame.y.last(), 1e-4f)
        val extreme = morph.at(2f)
        assertTrue(extreme.y.all { it in -SparklineHeadroom..(1f + SparklineHeadroom) })
        assertTrue(extreme.x.asList().zipWithNext().all { (a, b) -> a <= b })
    }
}
