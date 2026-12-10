package com.xbot.kotogram.shared

import com.xbot.kotogram.core.telegram.account.Account
import com.xbot.kotogram.core.telegram.di.AccountGraph

sealed interface AccountRoute {
    // Adapted from Telegram for iOS's AuthorizedApplicationContext: an account is shown only once it is signed in.
    data class SignedIn(
        val account: Account,
    ) : AccountRoute

    // Adapted from Telegram for iOS's UnauthorizedApplicationContext: it holds only the sign-in, to its end.
    data class SignIn(
        val graph: AccountGraph,
    ) : AccountRoute
}
