package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import io.xbot.tdlib.api.ChatInviteLink
import io.xbot.tdlib.api.ChatInviteLinks
import io.xbot.tdlib.api.ChatJoinRequest
import io.xbot.tdlib.api.ChatJoinRequests
import io.xbot.tdlib.api.CreateChatInviteLink
import io.xbot.tdlib.api.GetChatInviteLinks
import io.xbot.tdlib.api.GetChatJoinRequests
import io.xbot.tdlib.api.RevokeChatInviteLink
import kotlinx.coroutines.flow.filterNotNull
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
        val links = account.koinScope.get<InviteLinkRepository>()

        watching(links.chatInviteLinks(CHAT, ME, isRevoked = false)) { active ->
            watching(links.chatInviteLinks(CHAT, ME, isRevoked = true)) { revoked ->
                active.filterNotNull().first { it.isLoaded }
                revoked.filterNotNull().first { it.isLoaded }
                links.createChatInviteLink(CHAT, "new", expirationDate = 0, memberLimit = 0, createsJoinRequest = false)
                active.filterNotNull().first { it.items.map(ChatInviteLink::inviteLink) == listOf("new", "primary") }
                links.revokeChatInviteLink(CHAT, "new")

                active.filterNotNull().first { it.items.map(ChatInviteLink::inviteLink) == listOf("primary") }
                revoked.filterNotNull().first { it.items.map(ChatInviteLink::inviteLink) == listOf("new") }
            }
        }
    }

    @Test
    fun aProcessedRequestLeavesTheList() = runTelegram(tdLib, root) {
        val account = signIn(userId = ME)
        tdLib.results[GetChatJoinRequests(chatId = CHAT, limit = 50)] =
            ChatJoinRequests(totalCount = 2, requests = [ChatJoinRequest(userId = 7), ChatJoinRequest(userId = 8)])
        val links = account.koinScope.get<InviteLinkRepository>()

        watching(links.chatJoinRequests(CHAT, inviteLink = "", query = "")) { requests ->
            requests.filterNotNull().first { it.isLoaded }
            links.processChatJoinRequest(CHAT, userId = 7, approve = true)

            val left = requests.filterNotNull().first { it.items.map(ChatJoinRequest::userId) == listOf(8L) }
            assertEquals(1, left.totalCount)
        }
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
