package com.directline.domain.usecase

import com.directline.domain.repository.HistoryRepository
import com.directline.domain.repository.PreferencesRepository
import com.directline.domain.repository.TemplateRepository
import javax.inject.Inject

/**
 * Orchestrates permanent deletion of all local user data across history,
 * templates, and preferences.
 */
class DeleteAllLocalDataUseCase @Inject constructor(
  private val historyRepository: HistoryRepository,
  private val templateRepository: TemplateRepository,
  private val preferencesRepository: PreferencesRepository,
) {
  suspend operator fun invoke() {
    historyRepository.clearHistory()
    templateRepository.deleteAllTemplates()
    preferencesRepository.resetPreferences()
  }
}
