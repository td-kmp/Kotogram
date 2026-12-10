package com.xbot.kotogram.feature.auth.impl.screen.qr

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xbot.kotogram.core.telegram.auth.UnauthorizedAuthRepository
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.feature.auth.impl.extensions.localizedMessage
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import io.xbot.tdlib.api.AuthorizationStateWaitOtherDeviceConfirmation
import io.xbot.tdlib.api.AuthorizationStateWaitPhoneNumber
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Inject
@ViewModelKey
@ContributesIntoMap(AccountScope::class)
internal class QrViewModel(
    private val authRepository: UnauthorizedAuthRepository,
) : ViewModel() {

    val state: StateFlow<QrScreenState>
        field = MutableStateFlow(QrScreenState())

    init {
        viewModelScope.launch {
            authRepository.authorizationState.collect { authorizationState ->
                state.update {
                    it.copy(
                        link = (authorizationState as? AuthorizationStateWaitOtherDeviceConfirmation)
                            ?.link,
                        needsQrCode = authorizationState == AuthorizationStateWaitPhoneNumber,
                    )
                }
            }
        }
    }

    fun onAction(action: QrScreenAction) {
        when (action) {
            OnRequestQrCode -> onRequestQrCode()
        }
    }

    private fun onRequestQrCode() = viewModelScope.launch {
        val error = authRepository.requestQrCodeAuthentication().leftOrNull()
        state.update { it.copy(error = error?.localizedMessage()) }
    }
}
