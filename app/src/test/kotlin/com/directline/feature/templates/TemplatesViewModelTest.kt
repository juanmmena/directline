package com.directline.feature.templates

import com.directline.R
import com.directline.core.template.TemplateProcessor
import com.directline.core.ui.UiText
import com.directline.domain.model.MessageTemplate
import com.directline.testing.FakeTemplateRepository
import com.directline.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TemplatesViewModelTest {

  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  @Test
  fun `search filters templates by title or content`() = runTest {
    val repo = FakeTemplateRepository(
      listOf(
        MessageTemplate("1", "Greeting", "Hello!", null, null, 1L, 1L),
        MessageTemplate("2", "Address", "Send location", null, null, 2L, 2L),
      ),
    )
    val vm = TemplatesViewModel(repo, TemplateProcessor())
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

    vm.onAction(TemplatesUiAction.SearchQueryChanged("location"))

    assertEquals(1, vm.uiState.value.templates.size)
    assertEquals("2", vm.uiState.value.templates.first().id)
    collectJob.cancel()
  }

  @Test
  fun `saveTemplate rejects blank title with localized error`() = runTest {
    val vm = TemplatesViewModel(FakeTemplateRepository(), TemplateProcessor())
    var errorReceived: UiText? = null

    vm.saveTemplate(
      id = null,
      title = "   ",
      content = "Valid body",
      categoryName = null,
      onSuccess = {},
      onError = { errorReceived = it },
    )

    assertEquals(UiText.Resource(R.string.msg_template_title_required), errorReceived)
  }

  @Test
  fun `deleteTemplate removes item and emits snackbar effect`() = runTest {
    val repo = FakeTemplateRepository(
      listOf(MessageTemplate("1", "Greeting", "Hello!", null, null, 1L, 1L)),
    )
    val vm = TemplatesViewModel(repo, TemplateProcessor())
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

    vm.onAction(TemplatesUiAction.DeleteTemplate("1"))

    assertTrue(vm.uiState.value.templates.isEmpty())
    val effect = vm.effects.first() as TemplatesUiEffect.ShowSnackbar
    assertEquals(UiText.Resource(R.string.msg_template_deleted), effect.message)
    collectJob.cancel()
  }
}
