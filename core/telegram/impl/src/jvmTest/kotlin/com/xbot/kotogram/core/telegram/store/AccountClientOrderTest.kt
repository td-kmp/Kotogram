package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import io.xbot.tdlib.api.GetOption
import io.xbot.tdlib.api.OptionValueInteger
import io.xbot.tdlib.api.UpdateOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class AccountClientOrderTest {
    @Test
    fun anAnswerFindsEveryUpdateSentBeforeIt() = runTest {
        withContext(Dispatchers.Default) {
            val tdLib = FakeTdLib()
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            val store = AccountClient.Store()
            val client = AccountClient(tdLib, scope, store)
            try {
                repeat(ROUNDS) { round ->
                    repeat(UPDATES) {
                        val id = round * UPDATES + it + 1L
                        tdLib.sendUpdate(client.id, UpdateOption(name = "my_id", value = OptionValueInteger(id)))
                    }
                    val _ = runCatching { client.send(GetOption(name = "version")) }
                    assertEquals((round + 1L) * UPDATES, store.state.value.options.myUserId, "round $round")
                }
            } finally {
                withTimeoutOrNull(5.seconds) { client.close() }
                scope.cancel()
            }
        }
    }

    private companion object {
        const val ROUNDS = 200
        const val UPDATES = 50
    }
}
