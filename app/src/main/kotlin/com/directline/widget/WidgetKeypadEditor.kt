package com.directline.widget

data class WidgetKeypadState(
  val text: String = "",
  val cursor: Int = text.length,
)

data class WidgetKeypadWindow(
  val startIndex: Int,
  val endIndex: Int,
  val hasLeadingOverflow: Boolean,
  val hasTrailingOverflow: Boolean,
)

/**
 * Pure, testable keypad editing logic with arbitrary cursor positioning for the
 * home screen widget's built-in dialpad.
 */
object WidgetKeypadEditor {
  const val MAX_LENGTH = 20

  fun normalize(text: String, cursor: Int): WidgetKeypadState {
    val boundedText = text.take(MAX_LENGTH)
    return WidgetKeypadState(
      text = boundedText,
      cursor = cursor.coerceIn(0, boundedText.length),
    )
  }

  fun insertChar(state: WidgetKeypadState, ch: String): WidgetKeypadState {
    val normalized = normalize(state.text, state.cursor)
    if (ch.length != 1) return normalized
    val c = ch[0]
    val isAllowed = c == '+' || c in '0'..'9'
    if (!isAllowed) return normalized
    if (normalized.text.length >= MAX_LENGTH) return normalized
    if (c == '+' && (normalized.cursor != 0 || normalized.text.contains('+'))) {
      return normalized
    }

    val updatedText = buildString(normalized.text.length + 1) {
      append(normalized.text, 0, normalized.cursor)
      append(c)
      append(normalized.text, normalized.cursor, normalized.text.length)
    }
    return WidgetKeypadState(
      text = updatedText,
      cursor = normalized.cursor + 1,
    )
  }

  fun backspace(state: WidgetKeypadState): WidgetKeypadState {
    val normalized = normalize(state.text, state.cursor)
    if (normalized.cursor <= 0 || normalized.text.isEmpty()) return normalized

    val deleteIndex = normalized.cursor - 1
    val updatedText = buildString(normalized.text.length - 1) {
      append(normalized.text, 0, deleteIndex)
      append(normalized.text, normalized.cursor, normalized.text.length)
    }
    return WidgetKeypadState(
      text = updatedText,
      cursor = deleteIndex,
    )
  }

  fun moveCursorLeft(state: WidgetKeypadState): WidgetKeypadState {
    val normalized = normalize(state.text, state.cursor)
    return normalized.copy(cursor = (normalized.cursor - 1).coerceAtLeast(0))
  }

  fun moveCursorRight(state: WidgetKeypadState): WidgetKeypadState {
    val normalized = normalize(state.text, state.cursor)
    return normalized.copy(cursor = (normalized.cursor + 1).coerceAtMost(normalized.text.length))
  }

  fun setCursor(state: WidgetKeypadState, position: Int): WidgetKeypadState {
    val normalized = normalize(state.text, state.cursor)
    return normalized.copy(cursor = position.coerceIn(0, normalized.text.length))
  }

  /**
   * Positions the cursor relative to the tapped character.
   * First tap places the cursor right after the character so backspace deletes it immediately;
   * tapping the same character again when the cursor is already after it moves the cursor before it
   * (allowing insertion before index 0 as well).
   */
  fun tapCharacter(state: WidgetKeypadState, charIndex: Int): WidgetKeypadState {
    val normalized = normalize(state.text, state.cursor)
    if (charIndex !in normalized.text.indices) return normalized
    val targetCursor = if (normalized.cursor == charIndex + 1) charIndex else charIndex + 1
    return normalized.copy(cursor = targetCursor)
  }

  fun clear(): WidgetKeypadState = WidgetKeypadState(text = "", cursor = 0)

  /**
   * Computes a character slice that always contains the cursor while leaving room for
   * leading/trailing overflow ellipsis tokens when the number exceeds [maxVisibleChars].
   */
  fun visibleWindow(state: WidgetKeypadState, maxVisibleChars: Int): WidgetKeypadWindow {
    val normalized = normalize(state.text, state.cursor)
    val len = normalized.text.length
    val slots = maxVisibleChars.coerceAtLeast(3)

    if (len <= slots) {
      return WidgetKeypadWindow(
        startIndex = 0,
        endIndex = len,
        hasLeadingOverflow = false,
        hasTrailingOverflow = false,
      )
    }

    val edgeLimit = slots - 2
    if (normalized.cursor <= edgeLimit) {
      return WidgetKeypadWindow(
        startIndex = 0,
        endIndex = slots - 1,
        hasLeadingOverflow = false,
        hasTrailingOverflow = true,
      )
    }

    if (normalized.cursor >= len - edgeLimit) {
      return WidgetKeypadWindow(
        startIndex = len - (slots - 1),
        endIndex = len,
        hasLeadingOverflow = true,
        hasTrailingOverflow = false,
      )
    }

    val innerSlots = (slots - 2).coerceAtLeast(1)
    val startIndex = (normalized.cursor - innerSlots / 2).coerceIn(1, len - innerSlots - 1)
    return WidgetKeypadWindow(
      startIndex = startIndex,
      endIndex = startIndex + innerSlots,
      hasLeadingOverflow = true,
      hasTrailingOverflow = true,
    )
  }
}
