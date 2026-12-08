package com.xbot.kotogram.feature.auth.impl.screen.emailaddress

import androidx.compose.foundation.text.input.TextFieldState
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
import kotlinx.coroutines.flow.drop
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer

@AssistedInject
internal class EmailAddressViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    private val authRepository: UnauthorizedAuthRepository,
) : ViewModel(),
    OrbitContainerHost<EmailAddressScreenState, EmailAddressScreenState, Nothing> {

    @OptIn(SavedStateHandleSaveableApi::class)
    val email by savedStateHandle.saveable(saver = TextFieldState.Saver) { TextFieldState() }

    override val container =
        orbitContainer<EmailAddressScreenState, Nothing>(EmailAddressScreenState()) {
            snapshotFlow {
                email.text.toString()
            }.drop(1).collect { reduce { state.copy(error = null) } }
        }

    fun onAction(action: EmailAddressScreenAction) {
        when (action) {
            OnSubmit -> onSubmit()
        }
    }

    private fun onSubmit() = intent {
        val address = email.text.toString().trim()
        if (address.isEmpty() || state.isSubmitting) return@intent
        reduce { state.copy(isSubmitting = true, error = null) }
        val error = authRepository.setAuthenticationEmailAddress(address).leftOrNull()
        reduce { state.copy(isSubmitting = false, error = error?.localizedMessage()) }
    }

    @AssistedFactory
    @ViewModelAssistedFactoryKey(EmailAddressViewModel::class)
    @ContributesIntoMap(AccountScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): EmailAddressViewModel = create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): EmailAddressViewModel
    }
}
