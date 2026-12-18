package com.directline.core.rating

import com.directline.domain.model.RatePromptState
import com.directline.domain.model.RatePromptStatus

/**
 * Pure policy deciding when to remind the user to rate Directline on Google Play.
 */
object RatePromptPolicy {
  const val MIN_LAUNCHES_BEFORE_PROMPT = 5
  const val MIN_DAYS_SINCE_FIRST_OPEN = 3L
  const val REMIND_INTERVAL_DAYS = 14L

  private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L
  const val MIN_MILLIS_SINCE_FIRST_OPEN = MIN_DAYS_SINCE_FIRST_OPEN * MILLIS_PER_DAY
  const val REMIND_INTERVAL_MILLIS = REMIND_INTERVAL_DAYS * MILLIS_PER_DAY

  fun shouldShowPrompt(
    state: RatePromptState,
    nowMillis: Long,
  ): Boolean {
    if (state.status != RatePromptStatus.PENDING) return false
    if (state.firstOpenAtMillis <= 0L) return false
    if (state.launchCount < MIN_LAUNCHES_BEFORE_PROMPT) return false
    if (nowMillis - state.firstOpenAtMillis < MIN_MILLIS_SINCE_FIRST_OPEN) return false
    if (state.lastPromptAtMillis > 0L && nowMillis - state.lastPromptAtMillis < REMIND_INTERVAL_MILLIS) {
      return false
    }
    return true
  }
}
