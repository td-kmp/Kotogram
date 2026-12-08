package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.isLoaded
import com.xbot.kotogram.core.telegram.account.items
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.ChatInviteLink
import io.xbot.tdlib.api.ChatInviteLinks
import io.xbot.tdlib.api.ChatJoinRequest
import io.xbot.tdlib.api.ChatJoinRequests
import io.xbot.tdlib.api.CreateChatInviteLink
import io.xbot.tdlib.api.GetChatInviteLinks
import io.xbot.tdlib.api.GetChatJoinRequests
import io.xbot.tdlib.api.RevokeChatInviteLink
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultInviteLinkRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-invite-links").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun aCreatedLinkJoinsTheListAndARevokedOneMoves() = runTelegram(tdLib, root) {
        val account = signIn(userId = ME)
        tdLib.results[firstPage(isRevoked = false)] =
            ChatInviteLinks(totalCount = 1, inviteLinks = [link("primary", isPrimary = true)])
        tdLib.results[firstPage(isRevoked = true)] = ChatInviteLinks()
        tdLib.results[CreateChatInviteLink(chatId = CHAT, name = "new")] = link("new")
        tdLib.results[RevokeChatInviteLink(chatId = CHAT, inviteLink = "new")] =
            ChatInviteLinks(totalCount = 1, inviteLinks = [link("new", isRevoked = true)])
        val links = account.test.inviteLinkRepository

        val active = links.chatInviteLinksContext(CHAT, ME, isRevoked = false)
        val revoked = links.chatInviteLinksContext(CHAT, ME, isRevoked = true)
        active.state.first { it.isLoaded }
        revoked.state.first { it.isLoaded }
        links.createChatInviteLink(CHAT, "new", expirationDate = 0, memberLimit = 0, createsJoinRequest = false)
        active.state.first { it.items.map(ChatInviteLink::inviteLink) == ["new", "primary"] }
        links.revokeChatInviteLink(CHAT, "new")

        active.state.first { it.items.map(ChatInviteLink::inviteLink) == ["primary"] }
        revoked.state.first { it.items.map(ChatInviteLink::inviteLink) == ["new"] }
        active.close()
        revoked.close()
    }

    @Test
    fun aProcessedRequestLeavesTheList() = runTelegram(tdLib, root) {
        val account = signIn(userId = ME)
        tdLib.results[GetChatJoinRequests(chatId = CHAT, limit = 50)] =
            ChatJoinRequests(totalCount = 2, requests = [ChatJoinRequest(userId = 7), ChatJoinRequest(userId = 8)])
        val links = account.test.inviteLinkRepository

        val requests = links.chatJoinRequestsContext(CHAT, inviteLink = "", query = "")
        requests.state.first { it.isLoaded }
        links.processChatJoinRequest(CHAT, userId = 7, approve = true)

        requests.state.first { it.items.map(ChatJoinRequest::userId) == [8L] }
        assertEquals(1, requests.totalCount.value)
        requests.close()
    }

    private fun firstPage(isRevoked: Boolean) =
        GetChatInviteLinks(chatId = CHAT, creatorUserId = ME, isRevoked = isRevoked, limit = 50)

    private fun link(
        inviteLink: String,
        isPrimary: Boolean = false,
        isRevoked: Boolean = false,
    ) = ChatInviteLink(inviteLink = inviteLink, creatorUserId = ME, isPrimary = isPrimary, isRevoked = isRevoked)

    private companion object {
        const val ME = 1L
        const val CHAT = -5L
    }
}
