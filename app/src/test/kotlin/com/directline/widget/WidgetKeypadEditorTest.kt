package com.directline.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetKeypadEditorTest {

  @Test
  fun `insert appends digits and advances cursor when at end`() {
    var state = WidgetKeypadState()
    for (ch in listOf("+", "5", "7", "3", "0")) {
      state = WidgetKeypadEditor.insertChar(state, ch)
    }

    assertEquals("+5730", state.text)
    assertEquals(5, state.cursor)
  }

  @Test
  fun `insert places digit at arbitrary cursor position in middle`() {
    val initial = WidgetKeypadState(text = "+5730123", cursor = 4)
    val updated = WidgetKeypadEditor.insertChar(initial, "9")

    assertEquals("+57390123", updated.text)
    assertEquals(5, updated.cursor)
  }

  @Test
  fun `insert allows leading plus when cursor moved back to start`() {
    val initial = WidgetKeypadState(text = "573001234567", cursor = 0)
    val updated = WidgetKeypadEditor.insertChar(initial, "+")

    assertEquals("+573001234567", updated.text)
    assertEquals(1, updated.cursor)
  }

  @Test
  fun `insert rejects plus in middle or when plus already exists`() {
    val mid = WidgetKeypadState(text = "57300", cursor = 2)
    assertEquals(mid, WidgetKeypadEditor.insertChar(mid, "+"))

    val alreadyHasPlus = WidgetKeypadState(text = "+57300", cursor = 0)
    assertEquals(alreadyHasPlus, WidgetKeypadEditor.insertChar(alreadyHasPlus, "+"))
  }

  @Test
  fun `insert rejects non-keypad characters and enforces max length`() {
    val state = WidgetKeypadState(text = "+57", cursor = 3)
    assertEquals(state, WidgetKeypadEditor.insertChar(state, "a"))
    assertEquals(state, WidgetKeypadEditor.insertChar(state, "12"))
    assertEquals(state, WidgetKeypadEditor.insertChar(state, ""))

    val full = WidgetKeypadState(text = "1".repeat(WidgetKeypadEditor.MAX_LENGTH), cursor = 10)
    assertEquals(full, WidgetKeypadEditor.insertChar(full, "9"))
  }

  @Test
  fun `backspace deletes character immediately before cursor`() {
    val initial = WidgetKeypadState(text = "+57390123", cursor = 5)
    val updated = WidgetKeypadEditor.backspace(initial)

    assertEquals("+5730123", updated.text)
    assertEquals(4, updated.cursor)
  }

  @Test
  fun `backspace at start or on empty input is a no-op`() {
    val atStart = WidgetKeypadState(text = "+57300", cursor = 0)
    assertEquals(atStart, WidgetKeypadEditor.backspace(atStart))

    val empty = WidgetKeypadState(text = "", cursor = 0)
    assertEquals(empty, WidgetKeypadEditor.backspace(empty))
  }

  @Test
  fun `cursor movement clamps to valid range`() {
    var state = WidgetKeypadState(text = "123", cursor = 3)
    state = WidgetKeypadEditor.moveCursorRight(state)
    assertEquals(3, state.cursor)

    state = WidgetKeypadEditor.moveCursorLeft(state)
    assertEquals(2, state.cursor)

    state = WidgetKeypadEditor.setCursor(state, -5)
    assertEquals(0, state.cursor)

    state = WidgetKeypadEditor.moveCursorLeft(state)
    assertEquals(0, state.cursor)

    state = WidgetKeypadEditor.setCursor(state, 99)
    assertEquals(3, state.cursor)
  }

  @Test
  fun `tapCharacter places cursor after tapped digit and toggles before on second tap`() {
    val initial = WidgetKeypadState(text = "57300", cursor = 5)

    // Tap '3' (index 2) -> cursor goes right after '3' (index 3) so backspace deletes '3'
    val afterTap = WidgetKeypadEditor.tapCharacter(initial, 2)
    assertEquals(3, afterTap.cursor)

    // Tap '3' again -> cursor moves before '3' (index 2)
    val beforeTap = WidgetKeypadEditor.tapCharacter(afterTap, 2)
    assertEquals(2, beforeTap.cursor)

    // Tap first char '5' twice -> reaches cursor 0 so '+' can be inserted
    val afterFirst = WidgetKeypadEditor.tapCharacter(initial, 0)
    assertEquals(1, afterFirst.cursor)
    val beforeFirst = WidgetKeypadEditor.tapCharacter(afterFirst, 0)
    assertEquals(0, beforeFirst.cursor)

    // Out-of-bounds indices are ignored
    assertEquals(initial, WidgetKeypadEditor.tapCharacter(initial, -1))
    assertEquals(initial, WidgetKeypadEditor.tapCharacter(initial, 5))
  }

  @Test
  fun `clear resets both text and cursor`() {
    val cleared = WidgetKeypadEditor.clear()
    assertEquals("", cleared.text)
    assertEquals(0, cleared.cursor)
  }

  @Test
  fun `visibleWindow shows full text without overflow when within limit`() {
    val state = WidgetKeypadState(text = "+573001234567", cursor = 6)
    val window = WidgetKeypadEditor.visibleWindow(state, maxVisibleChars = 15)

    assertEquals(0, window.startIndex)
    assertEquals(13, window.endIndex)
    assertFalse(window.hasLeadingOverflow)
    assertFalse(window.hasTrailingOverflow)
  }

  @Test
  fun `visibleWindow always contains cursor across all positions and widths`() {
    val text = "+5730012345678901234"
    for (maxVisible in 3..WidgetKeypadEditor.MAX_LENGTH) {
      for (cursor in 0..text.length) {
        val window = WidgetKeypadEditor.visibleWindow(
          state = WidgetKeypadState(text, cursor),
          maxVisibleChars = maxVisible,
        )
        assertTrue(
          "Cursor $cursor out of [${window.startIndex}, ${window.endIndex}] for maxVisible=$maxVisible",
          cursor in window.startIndex..window.endIndex,
        )
        val renderedTokens = (window.endIndex - window.startIndex) +
          (if (window.hasLeadingOverflow) 1 else 0) +
          (if (window.hasTrailingOverflow) 1 else 0)
        assertTrue(
          "Rendered tokens $renderedTokens exceeded maxVisible=$maxVisible",
          renderedTokens <= maxVisible,
        )
      }
    }
  }
}
