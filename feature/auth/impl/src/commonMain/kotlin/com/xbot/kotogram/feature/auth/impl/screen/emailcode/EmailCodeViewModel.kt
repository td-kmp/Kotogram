package com.xbot.kotogram.feature.auth.impl.screen.emailcode

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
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
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.syntax.Syntax
import org.orbitmvi.orbit.viewmodel.orbitContainer

@AssistedInject
internal class EmailCodeViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    private val authRepository: UnauthorizedAuthRepository,
) : ViewModel(),
    OrbitContainerHost<EmailCodeScreenState, EmailCodeScreenState, Nothing> {

    @OptIn(SavedStateHandleSaveableApi::class)
    val code by savedStateHandle.saveable(saver = TextFieldState.Saver) { TextFieldState() }

    override val container = orbitContainer<EmailCodeScreenState, Nothing>(EmailCodeScreenState()) {
        coroutineScope {
            launch { followInput() }
            authRepository.authorizationState
                .filterIsInstance<AuthorizationStateWaitEmailCode>()
                .collect { authState ->
                    reduce {
                        state.copy(
                            emailPattern = authState.codeInfo.emailAddressPattern,
                            codeLength = authState.codeInfo.length,
                        )
                    }
                }
        }
    }

    private suspend fun Syntax<EmailCodeScreenState, Nothing>.followInput() {
        snapshotFlow { code.text.toString() }.drop(1).collect { value ->
            if (value.isNotEmpty()) reduce { state.copy(error = null) }
            if (state.codeLength > 0 && value.length == state.codeLength) onSubmit()
        }
    }

    fun onAction(action: EmailCodeScreenAction) {
        when (action) {
            OnSubmit -> onSubmit()
        }
    }

    private fun onSubmit() = intent {
        val value = code.text.toString()
        if (value.isEmpty() || state.isSubmitting) return@intent
        reduce { state.copy(isSubmitting = true, error = null) }
        val error = authRepository.checkAuthenticationEmailCode(value).leftOrNull()
        if (error != null) code.clearText()
        reduce { state.copy(isSubmitting = false, error = error?.localizedMessage()) }
    }

    @AssistedFactory
    @ViewModelAssistedFactoryKey(EmailCodeViewModel::class)
    @ContributesIntoMap(AccountScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): EmailCodeViewModel = create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): EmailCodeViewModel
    }
}
