package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.AuthorizationState
import io.xbot.tdlib.api.AuthorizationStateClosed
import io.xbot.tdlib.api.AuthorizationStateClosing
import io.xbot.tdlib.api.AuthorizationStateLoggingOut
import io.xbot.tdlib.api.AuthorizationStateReady
import io.xbot.tdlib.api.AuthorizationStateWaitTdlibParameters

val AuthorizationState?.isLoginStep: Boolean
    get() = this != null && this !is AuthorizationStateWaitTdlibParameters && !isSignedIn && !isEnding

internal val AuthorizationState?.isSignedIn: Boolean
    get() = this is AuthorizationStateReady

internal val AuthorizationState?.isEnding: Boolean
    get() = this is AuthorizationStateLoggingOut || this is AuthorizationStateClosing ||
        this is AuthorizationStateClosed

internal val AuthorizationState?.isLoggingOut: Boolean
    get() = this is AuthorizationStateLoggingOut
