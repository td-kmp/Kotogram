package com.xbot.kotogram.feature.auth.impl.screen.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xbot.kotogram.core.telegram.account.AccountRepository
import com.xbot.kotogram.core.telegram.auth.UnauthorizedAuthRepository
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.feature.auth.impl.extensions.back
import com.xbot.kotogram.feature.auth.impl.extensions.withAuthorizationState
import com.xbot.kotogram.feature.auth.impl.extensions.withMethod
import com.xbot.kotogram.feature.auth.impl.model.LoginEntry
import com.xbot.kotogram.feature.auth.impl.model.LoginFlow
import com.xbot.kotogram.feature.auth.impl.model.LoginMethod
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Inject
@ViewModelKey
@ContributesIntoMap(AccountScope::class)
internal class AuthViewModel(
    flow: LoginFlow,
    private val loginEntry: LoginEntry,
    authRepository: UnauthorizedAuthRepository,
    private val accountRepository: AccountRepository,
) : ViewModel() {

    val state: StateFlow<AuthScreenState>
        field = MutableStateFlow(AuthScreenState(flow = flow, method = loginEntry.method.value))

    init {
        viewModelScope.launch {
            authRepository.authorizationState.collect { authorizationState ->
                state.update { it.withAuthorizationState(authorizationState) }
            }
        }
    }

    fun onAction(action: AuthScreenAction) {
        when (action) {
            OnBack -> state.update { it.back() }
            OnPhoneLoginClick -> choose(LoginMethod.PhoneNumber)
            OnQrLoginClick -> onQrLoginClick()
        }
    }

    private fun choose(method: LoginMethod) {
        loginEntry.method.value = method
        state.update { it.withMethod(method) }
    }

    private fun onQrLoginClick() {
        if (!state.value.canUseQr) return
        choose(LoginMethod.QrCode)
        // Workaround: past a step the server answers AUTH_TOKEN_ALREADY_ACCEPTED, so sign-in starts over as in Unigram.
        if (state.value.step != null) {
            viewModelScope.launch { withContext(NonCancellable) { accountRepository.restartAuth() } }
        }
    }
}
