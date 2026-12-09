package com.directline.feature.templates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.directline.R
import com.directline.core.template.TemplateProcessResult
import com.directline.core.template.TemplateProcessor
import com.directline.core.ui.UiText
import com.directline.domain.model.MessageTemplate
import com.directline.domain.model.TemplateCategory
import com.directline.domain.repository.TemplateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TemplatesUiState(
  val templates: List<MessageTemplate> = emptyList(),
  val allTemplatesCount: Int = 0,
  val categoryCounts: Map<String, Int> = emptyMap(),
  val categories: List<TemplateCategory> = emptyList(),
  val searchQuery: String = "",
  val selectedCategoryId: String? = null,
)

sealed interface TemplatesUiAction {
  data class SearchQueryChanged(val query: String) : TemplatesUiAction
  data class SelectCategory(val categoryId: String?) : TemplatesUiAction
  data class DuplicateTemplate(val templateId: String) : TemplatesUiAction
  data class DeleteTemplate(val templateId: String) : TemplatesUiAction
  data object RestoreDefaultTemplates : TemplatesUiAction
}

sealed interface TemplatesUiEffect {
  data class ShowSnackbar(val message: UiText) : TemplatesUiEffect
}

private data class TemplateFilterState(
  val searchQuery: String = "",
  val selectedCategoryId: String? = null,
)

@HiltViewModel
class TemplatesViewModel @Inject constructor(
  private val templateRepository: TemplateRepository,
  private val templateProcessor: TemplateProcessor,
) : ViewModel() {

  private val filterState = MutableStateFlow(TemplateFilterState())
  private val effectsChannel = Channel<TemplatesUiEffect>(Channel.BUFFERED)
  val effects: Flow<TemplatesUiEffect> = effectsChannel.receiveAsFlow()

  val uiState: StateFlow<TemplatesUiState> = combine(
    templateRepository.observeTemplates(),
    templateRepository.observeCategories(),
    filterState,
  ) { templates, categories, filter ->
    val query = filter.searchQuery.trim()
    val countsByCategory = templates
      .mapNotNull { it.categoryId }
      .groupingBy { it }
      .eachCount()
    val filtered = templates.filter { template ->
      val matchesCategory = filter.selectedCategoryId == null ||
        template.categoryId == filter.selectedCategoryId
      val matchesQuery = query.isEmpty() ||
        template.title.contains(query, ignoreCase = true) ||
        template.content.contains(query, ignoreCase = true) ||
        (template.categoryName?.contains(query, ignoreCase = true) == true)
      matchesCategory && matchesQuery
    }
    TemplatesUiState(
      templates = filtered,
      allTemplatesCount = templates.size,
      categoryCounts = countsByCategory,
      categories = categories,
      searchQuery = filter.searchQuery,
      selectedCategoryId = filter.selectedCategoryId,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = TemplatesUiState(),
  )

  init {
    viewModelScope.launch {
      templateRepository.seedPredefinedTemplatesIfNeeded()
    }
  }

  fun onAction(action: TemplatesUiAction) {
    when (action) {
      is TemplatesUiAction.SearchQueryChanged -> filterState.update { it.copy(searchQuery = action.query) }
      is TemplatesUiAction.SelectCategory -> filterState.update {
        it.copy(selectedCategoryId = if (it.selectedCategoryId == action.categoryId) null else action.categoryId)
      }
      is TemplatesUiAction.DuplicateTemplate -> duplicateTemplate(action.templateId)
      is TemplatesUiAction.DeleteTemplate -> deleteTemplate(action.templateId)
      TemplatesUiAction.RestoreDefaultTemplates -> restoreDefaultTemplates()
    }
  }

  fun saveTemplate(
    id: String?,
    title: String,
    content: String,
    categoryName: String?,
    onSuccess: () -> Unit,
    onError: (UiText) -> Unit,
  ) {
    if (title.trim().isEmpty()) {
      onError(UiText.Resource(R.string.msg_template_title_required))
      return
    }
    if (content.trim().isEmpty()) {
      onError(UiText.Resource(R.string.msg_template_content_required))
      return
    }

    viewModelScope.launch {
      templateRepository.saveTemplate(
        id = id,
        title = title,
        content = content,
        categoryName = categoryName,
      )
      effectsChannel.trySend(
        TemplatesUiEffect.ShowSnackbar(
          UiText.Resource(if (id == null) R.string.msg_template_created else R.string.msg_template_updated),
        ),
      )
      onSuccess()
    }
  }

  private fun duplicateTemplate(templateId: String) {
    viewModelScope.launch {
      templateRepository.duplicateTemplate(templateId)
      effectsChannel.trySend(
        TemplatesUiEffect.ShowSnackbar(UiText.Resource(R.string.msg_template_duplicated)),
      )
    }
  }

  private fun deleteTemplate(templateId: String) {
    viewModelScope.launch {
      templateRepository.deleteTemplate(templateId)
      effectsChannel.trySend(
        TemplatesUiEffect.ShowSnackbar(UiText.Resource(R.string.msg_template_deleted)),
      )
    }
  }

  private fun restoreDefaultTemplates() {
    viewModelScope.launch {
      templateRepository.restoreDefaultTemplates()
      effectsChannel.trySend(
        TemplatesUiEffect.ShowSnackbar(UiText.Resource(R.string.msg_default_templates_added)),
      )
    }
  }

  fun extractVariables(content: String): List<String> =
    templateProcessor.extractVariableKeys(content)

  fun processTemplate(content: String, values: Map<String, String>): TemplateProcessResult =
    templateProcessor.process(content, values)
}
