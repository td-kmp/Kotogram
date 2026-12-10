package com.xbot.kotogram.feature.auth.impl.screen.code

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
import com.xbot.kotogram.feature.auth.impl.extensions.length
import com.xbot.kotogram.feature.auth.impl.extensions.localizedMessage
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import io.xbot.tdlib.api.AuthorizationStateWaitCode
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@AssistedInject
internal class CodeViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    private val authRepository: UnauthorizedAuthRepository,
) : ViewModel() {

    @OptIn(SavedStateHandleSaveableApi::class)
    val code by savedStateHandle.saveable(saver = TextFieldState.Saver) { TextFieldState() }

    val state: StateFlow<CodeScreenState>
        field = MutableStateFlow(CodeScreenState())

    init {
        viewModelScope.launch {
            coroutineScope {
                launch { followInput() }
                authRepository.authorizationState
                    .filterIsInstance<AuthorizationStateWaitCode>()
                    .collectLatest { authState ->
                        code.clearText()
                        state.update {
                            it.copy(
                                info = authState.codeInfo,
                                resendSecondsLeft = authState.codeInfo.timeout,
                            )
                        }
                        while (state.value.resendSecondsLeft > 0) {
                            delay(TICK_MILLIS)
                            state.update { it.copy(resendSecondsLeft = it.resendSecondsLeft - 1) }
                        }
                    }
            }
        }
    }

    private suspend fun followInput() {
        snapshotFlow { code.text.toString() }.drop(1).collect { value ->
            if (value.isNotEmpty()) state.update { it.copy(error = null) }
            val length = state.value.info?.type?.length ?: 0
            if (length > 0 && value.length == length) submit()
        }
    }

    fun onAction(action: CodeScreenAction) {
        when (action) {
            OnSubmit -> submit()
            OnResend -> onResend()
        }
    }

    private fun onResend() = viewModelScope.launch {
        if (!state.value.canResend) return@launch
        authRepository.resendAuthenticationCode().onLeft { error ->
            state.update { it.copy(error = error.localizedMessage()) }
        }
    }

    private fun submit() = viewModelScope.launch {
        val value = code.text.toString()
        if (value.isEmpty() || state.value.isSubmitting) return@launch
        state.update { it.copy(isSubmitting = true, error = null) }
        val error = authRepository.checkAuthenticationCode(value).leftOrNull()
        if (error != null) code.clearText()
        state.update { it.copy(isSubmitting = false, error = error?.localizedMessage()) }
    }

    private companion object {
        const val TICK_MILLIS = 1_000L
    }

    @AssistedFactory
    @ViewModelAssistedFactoryKey(CodeViewModel::class)
    @ContributesIntoMap(AccountScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): CodeViewModel = create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): CodeViewModel
    }
}
