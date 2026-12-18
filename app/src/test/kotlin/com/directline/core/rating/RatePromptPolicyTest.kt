package com.directline.core.rating

import com.directline.domain.model.RatePromptState
import com.directline.domain.model.RatePromptStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RatePromptPolicyTest {

  private val dayMs = 24L * 60L * 60L * 1000L
  private val firstOpen = 1_000_000_000L

  @Test
  fun `does not show when first open timestamp is unset`() {
    val state = RatePromptState(
      firstOpenAtMillis = 0L,
      launchCount = 10,
      status = RatePromptStatus.PENDING,
    )
    assertFalse(RatePromptPolicy.shouldShowPrompt(state, firstOpen + 10 * dayMs))
  }

  @Test
  fun `does not show before minimum launches`() {
    val state = RatePromptState(
      firstOpenAtMillis = firstOpen,
      launchCount = RatePromptPolicy.MIN_LAUNCHES_BEFORE_PROMPT - 1,
      status = RatePromptStatus.PENDING,
    )
    assertFalse(RatePromptPolicy.shouldShowPrompt(state, firstOpen + 10 * dayMs))
  }

  @Test
  fun `does not show before minimum days since first open`() {
    val state = RatePromptState(
      firstOpenAtMillis = firstOpen,
      launchCount = RatePromptPolicy.MIN_LAUNCHES_BEFORE_PROMPT,
      status = RatePromptStatus.PENDING,
    )
    val beforeThreshold = firstOpen + RatePromptPolicy.MIN_MILLIS_SINCE_FIRST_OPEN - 1L
    assertFalse(RatePromptPolicy.shouldShowPrompt(state, beforeThreshold))
  }

  @Test
  fun `shows when minimum launches and days since first open are met`() {
    val state = RatePromptState(
      firstOpenAtMillis = firstOpen,
      launchCount = RatePromptPolicy.MIN_LAUNCHES_BEFORE_PROMPT,
      status = RatePromptStatus.PENDING,
    )
    val atThreshold = firstOpen + RatePromptPolicy.MIN_MILLIS_SINCE_FIRST_OPEN
    assertTrue(RatePromptPolicy.shouldShowPrompt(state, atThreshold))
  }

  @Test
  fun `does not show again within snooze interval after last prompt`() {
    val lastPrompt = firstOpen + 5 * dayMs
    val state = RatePromptState(
      firstOpenAtMillis = firstOpen,
      launchCount = 12,
      lastPromptAtMillis = lastPrompt,
      status = RatePromptStatus.PENDING,
    )
    val beforeRemind = lastPrompt + RatePromptPolicy.REMIND_INTERVAL_MILLIS - 1L
    assertFalse(RatePromptPolicy.shouldShowPrompt(state, beforeRemind))
  }

  @Test
  fun `shows again once snooze interval has elapsed`() {
    val lastPrompt = firstOpen + 5 * dayMs
    val state = RatePromptState(
      firstOpenAtMillis = firstOpen,
      launchCount = 12,
      lastPromptAtMillis = lastPrompt,
      status = RatePromptStatus.PENDING,
    )
    val atRemind = lastPrompt + RatePromptPolicy.REMIND_INTERVAL_MILLIS
    assertTrue(RatePromptPolicy.shouldShowPrompt(state, atRemind))
  }

  @Test
  fun `never shows when already rated`() {
    val state = RatePromptState(
      firstOpenAtMillis = firstOpen,
      launchCount = 50,
      lastPromptAtMillis = firstOpen + 3 * dayMs,
      status = RatePromptStatus.RATED,
    )
    assertFalse(RatePromptPolicy.shouldShowPrompt(state, firstOpen + 365 * dayMs))
  }

  @Test
  fun `never shows when user opted out`() {
    val state = RatePromptState(
      firstOpenAtMillis = firstOpen,
      launchCount = 50,
      lastPromptAtMillis = firstOpen + 3 * dayMs,
      status = RatePromptStatus.OPTED_OUT,
    )
    assertFalse(RatePromptPolicy.shouldShowPrompt(state, firstOpen + 365 * dayMs))
  }
}
