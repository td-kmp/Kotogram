package com.xbot.kotogram.feature.auth.impl.screen.auth

import androidx.lifecycle.ViewModel
import com.xbot.kotogram.core.telegram.account.AccountRepository
import com.xbot.kotogram.core.telegram.auth.UnauthorizedAuthRepository
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.feature.auth.api.AuthStep
import com.xbot.kotogram.feature.auth.impl.extensions.toAuthStep
import com.xbot.kotogram.feature.auth.impl.model.LoginEntry
import com.xbot.kotogram.feature.auth.impl.model.LoginFlow
import com.xbot.kotogram.feature.auth.impl.model.LoginMethod
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import io.xbot.tdlib.api.AuthorizationState
import io.xbot.tdlib.api.AuthorizationStateReady
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer

@Inject
@ViewModelKey
@ContributesIntoMap(AccountScope::class, binding = binding<ViewModel>())
internal class AuthViewModel(
    private val flow: LoginFlow,
    private val loginEntry: LoginEntry,
    private val authRepository: UnauthorizedAuthRepository,
    private val accountRepository: AccountRepository,
) : ViewModel(),
    OrbitContainerHost<AuthScreenState, AuthScreenState, Nothing> {

    private val dismissedStep = MutableStateFlow<AuthStep?>(null)

    private var firstStep: AuthStep? = null

    override val container =
        orbitContainer<AuthScreenState, Nothing>(AuthScreenState(flow = flow)) {
            val stepsUntilReplaced = authRepository.authorizationState.filter { it != AuthorizationStateReady }
            combine(loginEntry.method, stepsUntilReplaced, dismissedStep, ::AuthInputs)
                .collect { (method, authorizationState, dismissed) ->
                    val step = authorizationState.toAuthStep()
                    if (dismissed != null && step != dismissed) dismissedStep.value = null
                    val backStack = backStack(method, step, dismissed)
                    val first = firstStep ?: backStack.last().also { firstStep = it }
                    reduce {
                        state.copy(
                            backStack = backStack,
                            hasLeftFirstStep = state.hasLeftFirstStep || backStack.last() != first,
                        )
                    }
                }
        }

    fun onAction(action: AuthScreenAction) {
        when (action) {
            OnBack -> onBack()
            OnEntrySubmitted -> dismissedStep.value = null
            OnPhoneLoginClick -> loginEntry.method.value = LoginMethod.PhoneNumber
            OnQrLoginClick -> onQrLoginClick()
        }
    }

    private fun onBack() = intent {
        if (state.backStack.size > 1) dismissedStep.value = state.backStack.last()
    }

    private fun onQrLoginClick() = intent {
        if (flow != QrCodeFirst) return@intent
        loginEntry.method.value = LoginMethod.QrCode
        // Workaround: past a step the server answers AUTH_TOKEN_ALREADY_ACCEPTED, so sign-in starts over as in Unigram.
        if (authRepository.authorizationState.first().toAuthStep() != null) {
            withContext(NonCancellable) { accountRepository.restartAuth() }
        }
    }

    private fun backStack(
        method: LoginMethod,
        step: AuthStep?,
        dismissed: AuthStep?,
    ): List<AuthStep> {
        val entry = if (method == QrCode && step == null) {
            AuthStep.QrCode
        } else {
            AuthStep.PhoneNumber
        }
        return listOfNotNull(entry, step?.takeUnless { it == dismissed })
    }
}

private data class AuthInputs(
    val method: LoginMethod,
    val authorizationState: AuthorizationState,
    val dismissed: AuthStep?,
)
