package com.xbot.kotogram.shared.root

import com.xbot.kotogram.core.telegram.account.Account
import com.xbot.kotogram.core.telegram.di.AccountGraph

sealed interface RootRoute {
    // Adapted from Telegram for iOS's AuthorizedApplicationContext: an account is shown only once it is signed in.
    data class Authorized(
        val account: Account,
    ) : RootRoute

    // Adapted from Telegram for iOS's UnauthorizedApplicationContext: it holds only the sign-in, to its end.
    data class Unauthorized(
        val graph: AccountGraph,
    ) : RootRoute
}
