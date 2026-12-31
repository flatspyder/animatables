package com.singleoriginapps.animatables

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class Phase1To3UnitTest {
    @Test
    fun timelineTaskEqualityHashCodeCopyAndToString() {
        val original = TimelineTask("Upload", TaskStatus.Active, "Uploading files")
        val same = TimelineTask("Upload", TaskStatus.Active, "Uploading files")
        val renamed = original.copy(name = "Publish")
        val completed = original.copy(status = TaskStatus.Complete, description = "Uploaded")

        assertEquals(original, same)
        assertEquals(original.hashCode(), same.hashCode())
        assertEquals(original, original)
        assertNotEquals<Any?>(original, null)
        assertNotEquals<Any>(original, "Upload")
        assertNotEquals(original, renamed)
        assertNotEquals(original, completed)

        assertEquals("Publish", renamed.name)
        assertEquals(TaskStatus.Active, renamed.status)
        assertEquals("Uploading files", renamed.description)

        assertEquals("Upload", completed.name)
        assertEquals(TaskStatus.Complete, completed.status)
        assertEquals("Uploaded", completed.description)

        assertEquals(
            "TimelineTask(name=Upload, status=Active, description=Uploading files)",
            original.toString(),
        )
        assertEquals(
            listOf(TaskStatus.Pending, TaskStatus.Active, TaskStatus.Complete, TaskStatus.Failed),
            TaskStatus.entries,
        )
    }

    @Test
    fun rotatingPhraseWrapsPositiveNegativeAndEmptyLists() {
        assertEquals("", rotatingPhrase(emptyList(), 0))
        assertEquals("", rotatingPhrase(emptyList(), -3))

        val items = listOf("Explore", "Create", "Share")
        assertEquals("Explore", rotatingPhrase(items, 0))
        assertEquals("Create", rotatingPhrase(items, 1))
        assertEquals("Share", rotatingPhrase(items, 2))
        assertEquals("Explore", rotatingPhrase(items, 3))
        assertEquals("Share", rotatingPhrase(items, -1))
        assertEquals("Create", rotatingPhrase(items, -2))
        assertEquals("Explore", rotatingPhrase(items, -3))
        assertEquals("Share", rotatingPhrase(items, -4))
    }

    @Test
    fun validSpokenRangeFiltersNullEmptyAndOutOfBoundsRanges() {
        val caption = "Meet me by the river"
        assertNull(validSpokenRange(caption, null))
        assertNull(validSpokenRange("", 0..0))
        assertNull(validSpokenRange(caption, 5..2))
        assertNull(validSpokenRange(caption, -1..3))
        assertNull(validSpokenRange(caption, 0..caption.length))
        assertNull(validSpokenRange(caption, caption.length..caption.length))

        assertEquals(0..0, validSpokenRange(caption, 0..0))
        assertEquals(0..3, validSpokenRange(caption, 0..3))
        assertEquals(15..19, validSpokenRange(caption, 15..19))
        assertEquals(0..caption.lastIndex, validSpokenRange(caption, 0..caption.lastIndex))
    }

    @Test
    fun normalizedFractionClampsAndSanitizesNonFiniteValues() {
        assertEquals(0f, normalizedFraction(Float.NaN))
        assertEquals(0f, normalizedFraction(Float.NEGATIVE_INFINITY))
        assertEquals(0f, normalizedFraction(-0.25f))
        assertEquals(0f, normalizedFraction(0f))
        assertEquals(0.35f, normalizedFraction(0.35f))
        assertEquals(1f, normalizedFraction(1f))
        assertEquals(1f, normalizedFraction(2.5f))
        assertEquals(1f, normalizedFraction(Float.POSITIVE_INFINITY))
    }

    @Test
    fun timerTextFormatsBoundariesAndRejectsNegatives() {
        assertEquals("00:00", timerText(0))
        assertEquals("00:09", timerText(9))
        assertEquals("00:59", timerText(59))
        assertEquals("01:00", timerText(60))
        assertEquals("09:05", timerText(545))
        assertEquals("59:59", timerText(3599))
        assertEquals("1:00:00", timerText(3600))
        assertEquals("10:00:05", timerText(36005))
        assertEquals("240:00:00", timerText(864_000L))
        assertFailsWith<IllegalArgumentException> { timerText(-1) }
        assertFailsWith<IllegalArgumentException> { timerText(Long.MIN_VALUE) }
    }

    @Test
    fun actionButtonAndStateEnumsExposeExpectedValues() {
        assertEquals(
            listOf(ActionButtonWidth.Current, ActionButtonWidth.WidestLabel),
            ActionButtonWidth.entries,
        )
        assertEquals(
            listOf(
                AsyncActionState.Idle,
                AsyncActionState.Working,
                AsyncActionState.Success,
                AsyncActionState.Error,
            ),
            AsyncActionState.entries,
        )
    }
}
