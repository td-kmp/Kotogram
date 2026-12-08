package com.xbot.kotogram.core.telegram.network

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.ConnectionStateConnecting
import io.xbot.tdlib.api.ConnectionStateUpdating
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultNetworkRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-network-state").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theNetworkStateIsTdlibsOwn() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val repository = account.test.networkRepository
        assertEquals(ConnectionStateConnecting, repository.networkState.value)

        tdLib.setConnectionState(clientOf(account.id), ConnectionStateUpdating)

        repository.networkState.first { it == ConnectionStateUpdating }
    }
}
