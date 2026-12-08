package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import io.xbot.tdlib.api.GetOption
import io.xbot.tdlib.api.OptionValueInteger
import io.xbot.tdlib.api.UpdateOption
import io.xbot.tdlib.client.TdClient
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

class AccountStoreOrderTest {
    @Test
    fun anAnswerFindsEveryUpdateSentBeforeIt() = runTest {
        withContext(Dispatchers.Default) {
            val tdLib = FakeTdLib()
            val client = TdClient.create(tdLib)
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            val store = AccountStore(client, scope)
            store.start()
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
                scope.cancel()
                withTimeoutOrNull(5.seconds) { client.close() }
            }
        }
    }

    private companion object {
        const val ROUNDS = 200
        const val UPDATES = 50
    }
}
