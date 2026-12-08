package com.xbot.kotogram.core.telegram.privacy

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.account.values
import io.xbot.tdlib.api.ConnectedWebsite
import io.xbot.tdlib.api.ConnectedWebsites
import io.xbot.tdlib.api.GetActiveSessions
import io.xbot.tdlib.api.GetConnectedWebsites
import io.xbot.tdlib.api.Session
import io.xbot.tdlib.api.SessionDeviceTypeAndroid
import io.xbot.tdlib.api.SessionTypeDevice
import io.xbot.tdlib.api.Sessions
import io.xbot.tdlib.api.UnconfirmedSession
import io.xbot.tdlib.api.UpdateUnconfirmedSession
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test

class DefaultActiveSessionsRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-sessions").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun sessionsReloadForANewOneAndTakeThisAccountsChanges() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[GetActiveSessions] = Sessions(sessions = [session(1, isCurrent = true), session(2)])
        val sessions = account.test.activeSessionsRepository

        watching(sessions.activeSessions()) { list ->
            list.first { it?.sessions?.size == 2 }
            tdLib.results[GetActiveSessions] =
                Sessions(sessions = [session(1, isCurrent = true), session(2), session(3, isUnconfirmed = true)])
            tdLib.sendUpdate(
                client,
                UpdateUnconfirmedSession(UnconfirmedSession(type = SessionTypeDevice(), deviceModel = "Pixel"), 1),
            )
            list.first { it?.sessions?.size == 3 }
            sessions.unconfirmedSessions.first { it.count == 1 && it.latest?.deviceModel == "Pixel" }
            sessions.confirmSession(3)
            list.first { it?.sessions?.single { session -> session.id == 3L }?.isUnconfirmed == false }
            sessions.terminateAllOtherSessions()

            list.first { it?.sessions?.map(Session::id) == listOf(1L) }
        }
    }

    @Test
    fun aDisconnectedWebsiteLeaves() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetConnectedWebsites] =
            ConnectedWebsites(websites = [ConnectedWebsite(id = 5), ConnectedWebsite(id = 6)])
        val websites = account.test.webSessionsRepository

        watching(websites.connectedWebsites().values()) { list ->
            list.first { it?.websites?.size == 2 }
            websites.disconnectWebsite(5)

            list.first { it?.websites?.map(ConnectedWebsite::id) == listOf(6L) }
        }
    }

    private fun session(
        id: Long,
        isCurrent: Boolean = false,
        isUnconfirmed: Boolean = false,
    ) = Session(id = id, isCurrent = isCurrent, isUnconfirmed = isUnconfirmed, deviceType = SessionDeviceTypeAndroid)
}
