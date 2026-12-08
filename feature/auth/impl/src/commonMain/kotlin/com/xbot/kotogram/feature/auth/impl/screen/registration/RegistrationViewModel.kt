package com.xbot.kotogram.feature.auth.impl.screen.registration

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.xbot.kotogram.core.telegram.auth.UnauthorizedAuthRepository
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.feature.auth.impl.extensions.localizedMessage
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import io.xbot.tdlib.api.AuthorizationStateWaitRegistration
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@AssistedInject
internal class RegistrationViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    private val authRepository: UnauthorizedAuthRepository,
) : ViewModel() {

    @OptIn(SavedStateHandleSaveableApi::class)
    val firstName by savedStateHandle.saveable(saver = TextFieldState.Saver) { TextFieldState() }

    @OptIn(SavedStateHandleSaveableApi::class)
    val lastName by savedStateHandle.saveable(saver = TextFieldState.Saver) { TextFieldState() }

    var photo: ByteArray? by mutableStateOf(null)
        private set

    val state: StateFlow<RegistrationScreenState>
        field = MutableStateFlow(RegistrationScreenState())

    init {
        viewModelScope.launch {
            coroutineScope {
                launch { followInput() }
                authRepository.authorizationState
                    .filterIsInstance<AuthorizationStateWaitRegistration>()
                    .collect { authState ->
                        state.update { it.copy(termsOfService = authState.termsOfService.text.text) }
                    }
            }
        }
    }

    private suspend fun followInput() {
        merge(
            snapshotFlow { firstName.text.toString() }.drop(1),
            snapshotFlow { lastName.text.toString() }.drop(1),
        ).collect { state.update { it.copy(error = null) } }
    }

    fun onAction(action: RegistrationScreenAction) {
        when (action) {
            is OnTermsVisibilityChange -> onTermsVisibilityChange(
                action.visible,
            )

            is OnPhotoPicked -> photo = action.jpeg

            OnSubmit -> onSubmit()
        }
    }

    private fun onTermsVisibilityChange(visible: Boolean) = viewModelScope.launch {
        state.update { it.copy(isTermsVisible = visible) }
    }

    private fun onSubmit() = viewModelScope.launch {
        val first = firstName.text.toString().trim()
        if (first.isEmpty() || state.value.isSubmitting) return@launch
        state.update { it.copy(isSubmitting = true, error = null) }
        val error = authRepository.registerUser(
            first,
            lastName.text.toString().trim(),
            photo,
        ).leftOrNull()
        state.update { it.copy(isSubmitting = false, error = error?.localizedMessage()) }
    }

    @AssistedFactory
    @ViewModelAssistedFactoryKey(RegistrationViewModel::class)
    @ContributesIntoMap(AccountScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): RegistrationViewModel = create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): RegistrationViewModel
    }
}
