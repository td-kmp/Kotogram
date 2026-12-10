package com.xbot.kotogram.feature.auth.impl.extensions

import com.xbot.kotogram.feature.auth.impl.model.LoginMethod
import com.xbot.kotogram.feature.auth.impl.screen.auth.AuthScreenState
import io.xbot.tdlib.api.AuthorizationState
import io.xbot.tdlib.api.AuthorizationStateClosed
import io.xbot.tdlib.api.AuthorizationStateClosing
import io.xbot.tdlib.api.AuthorizationStateLoggingOut
import io.xbot.tdlib.api.AuthorizationStateReady
import io.xbot.tdlib.api.AuthorizationStateWaitTdlibParameters

// Adapted from Telegram X's MainActivity: each updateAuthorizationState of a sign-in shows its step over the entry.
internal fun AuthScreenState.withAuthorizationState(authorizationState: AuthorizationState): AuthScreenState =
    when (authorizationState) {
        AuthorizationStateWaitTdlibParameters,
        AuthorizationStateReady,
        AuthorizationStateLoggingOut,
        AuthorizationStateClosing,
        AuthorizationStateClosed,
        -> this

        else -> {
            val shown = copy(step = authorizationState.toAuthStep(), isStepHidden = false)
            shown.copy(firstStep = firstStep ?: shown.backStack.last()).withLeftFirstStep()
        }
    }

// Adapted from Telegram X's navigation: back leaves a step for the entry until TDLib's next update shows one.
internal fun AuthScreenState.back(): AuthScreenState =
    if (step != null && !isStepHidden) copy(isStepHidden = true).withLeftFirstStep() else this

internal fun AuthScreenState.withMethod(method: LoginMethod): AuthScreenState =
    copy(method = method).withLeftFirstStep()

private fun AuthScreenState.withLeftFirstStep(): AuthScreenState {
    val isPastFirstStep = firstStep != null && backStack.last() != firstStep
    return copy(hasLeftFirstStep = hasLeftFirstStep || isPastFirstStep)
}
