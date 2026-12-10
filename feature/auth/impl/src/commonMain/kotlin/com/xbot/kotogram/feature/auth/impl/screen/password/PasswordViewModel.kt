package com.xbot.kotogram.feature.auth.impl.screen.password

import androidx.compose.foundation.text.input.TextFieldState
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
import io.xbot.tdlib.api.AuthorizationStateWaitPassword
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@AssistedInject
internal class PasswordViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    private val authRepository: UnauthorizedAuthRepository,
) : ViewModel() {

    @OptIn(SavedStateHandleSaveableApi::class)
    val password by savedStateHandle.saveable(saver = TextFieldState.Saver) { TextFieldState() }

    @OptIn(SavedStateHandleSaveableApi::class)
    val recoveryCode by savedStateHandle.saveable(saver = TextFieldState.Saver) { TextFieldState() }

    val state: StateFlow<PasswordScreenState>
        field = MutableStateFlow(PasswordScreenState())

    init {
        viewModelScope.launch {
            coroutineScope {
                launch { followInput() }
                authRepository.authorizationState
                    .filterIsInstance<AuthorizationStateWaitPassword>()
                    .collect { authState ->
                        state.update {
                            it.copy(
                                hint = authState.passwordHint,
                                hasRecoveryEmail = authState.hasRecoveryEmailAddress,
                                recoveryEmailPattern = authState.recoveryEmailAddressPattern,
                            )
                        }
                    }
            }
        }
    }

    private suspend fun followInput() {
        val passwordInput = snapshotFlow { password.text.toString() }.drop(1)
        val codeInput = snapshotFlow { recoveryCode.text.toString() }.drop(1)
        merge(passwordInput, codeInput).collect { value ->
            if (value.isNotEmpty()) state.update { it.copy(error = null) }
            if (state.value.isRecovering && recoveryCode.text.length == RECOVERY_CODE_LENGTH) onSubmit()
        }
    }

    fun onAction(action: PasswordScreenAction) {
        when (action) {
            OnSubmit -> onSubmit()
            OnForgotPassword -> onForgotPassword()
        }
    }

    private fun onSubmit() = viewModelScope.launch {
        if (state.value.isSubmitting) return@launch
        state.update { it.copy(isSubmitting = true, error = null) }
        val result = if (state.value.isRecovering) {
            authRepository.recoverAuthenticationPassword(recoveryCode.text.toString(), newPassword = "", newHint = "")
                .mapLeft { it.localizedMessage() }
        } else {
            authRepository.checkAuthenticationPassword(password.text.toString()).mapLeft { it.localizedMessage() }
        }
        state.update { it.copy(isSubmitting = false, error = result.leftOrNull()) }
    }

    private fun onForgotPassword() = viewModelScope.launch {
        if (!state.value.hasRecoveryEmail) return@launch
        authRepository.requestAuthenticationPasswordRecovery().fold(
            ifLeft = { error -> state.update { it.copy(error = error.localizedMessage()) } },
            ifRight = { state.update { it.copy(isRecovering = true, error = null) } },
        )
    }

    companion object {
        const val RECOVERY_CODE_LENGTH = 6
    }

    @AssistedFactory
    @ViewModelAssistedFactoryKey(PasswordViewModel::class)
    @ContributesIntoMap(AccountScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): PasswordViewModel = create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): PasswordViewModel
    }
}
