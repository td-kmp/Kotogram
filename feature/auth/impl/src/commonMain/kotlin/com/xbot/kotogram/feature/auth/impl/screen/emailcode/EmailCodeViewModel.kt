package com.xbot.kotogram.feature.auth.impl.screen.emailcode

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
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
import io.xbot.tdlib.api.AuthorizationStateWaitEmailCode
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@AssistedInject
internal class EmailCodeViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    private val authRepository: UnauthorizedAuthRepository,
) : ViewModel() {

    @OptIn(SavedStateHandleSaveableApi::class)
    val code by savedStateHandle.saveable(saver = TextFieldState.Saver) { TextFieldState() }

    val state: StateFlow<EmailCodeScreenState>
        field = MutableStateFlow(EmailCodeScreenState())

    init {
        viewModelScope.launch {
            coroutineScope {
                launch { followInput() }
                authRepository.authorizationState
                    .filterIsInstance<AuthorizationStateWaitEmailCode>()
                    .collect { authState ->
                        state.update {
                            it.copy(
                                emailPattern = authState.codeInfo.emailAddressPattern,
                                codeLength = authState.codeInfo.length,
                            )
                        }
                    }
            }
        }
    }

    private suspend fun followInput() {
        snapshotFlow { code.text.toString() }.drop(1).collect { value ->
            if (value.isNotEmpty()) state.update { it.copy(error = null) }
            if (state.value.codeLength > 0 && value.length == state.value.codeLength) onSubmit()
        }
    }

    fun onAction(action: EmailCodeScreenAction) {
        when (action) {
            OnSubmit -> onSubmit()
        }
    }

    private fun onSubmit() = viewModelScope.launch {
        val value = code.text.toString()
        if (value.isEmpty() || state.value.isSubmitting) return@launch
        state.update { it.copy(isSubmitting = true, error = null) }
        val error = authRepository.checkAuthenticationEmailCode(value).leftOrNull()
        if (error != null) code.clearText()
        state.update { it.copy(isSubmitting = false, error = error?.localizedMessage()) }
    }

    @AssistedFactory
    @ViewModelAssistedFactoryKey(EmailCodeViewModel::class)
    @ContributesIntoMap(AccountScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): EmailCodeViewModel = create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): EmailCodeViewModel
    }
}
