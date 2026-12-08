package com.xbot.kotogram.feature.auth.impl.screen.emailaddress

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@AssistedInject
internal class EmailAddressViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    private val authRepository: UnauthorizedAuthRepository,
) : ViewModel() {

    @OptIn(SavedStateHandleSaveableApi::class)
    val email by savedStateHandle.saveable(saver = TextFieldState.Saver) { TextFieldState() }

    val state: StateFlow<EmailAddressScreenState>
        field = MutableStateFlow(EmailAddressScreenState())

    init {
        viewModelScope.launch {
            snapshotFlow {
                email.text.toString()
            }.drop(1).collect { state.update { it.copy(error = null) } }
        }
    }

    fun onAction(action: EmailAddressScreenAction) {
        when (action) {
            OnSubmit -> onSubmit()
        }
    }

    private fun onSubmit() = viewModelScope.launch {
        val address = email.text.toString().trim()
        if (address.isEmpty() || state.value.isSubmitting) return@launch
        state.update { it.copy(isSubmitting = true, error = null) }
        val error = authRepository.setAuthenticationEmailAddress(address).leftOrNull()
        state.update { it.copy(isSubmitting = false, error = error?.localizedMessage()) }
    }

    @AssistedFactory
    @ViewModelAssistedFactoryKey(EmailAddressViewModel::class)
    @ContributesIntoMap(AccountScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): EmailAddressViewModel = create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): EmailAddressViewModel
    }
}
