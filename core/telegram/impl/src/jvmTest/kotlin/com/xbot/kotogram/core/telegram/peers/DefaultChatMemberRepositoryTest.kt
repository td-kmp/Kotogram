package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.isLoaded
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.account.values
import com.xbot.kotogram.core.telegram.store.chat
import io.xbot.tdlib.api.ChatMember
import io.xbot.tdlib.api.ChatMemberStatus
import io.xbot.tdlib.api.ChatMemberStatusBanned
import io.xbot.tdlib.api.ChatMemberStatusMember
import io.xbot.tdlib.api.ChatMembers
import io.xbot.tdlib.api.GetChatMember
import io.xbot.tdlib.api.GetSupergroupMembers
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.SupergroupMembersFilter
import io.xbot.tdlib.api.SupergroupMembersFilterBanned
import io.xbot.tdlib.api.SupergroupMembersFilterRecent
import io.xbot.tdlib.api.SupergroupMembersFilterSearch
import io.xbot.tdlib.api.UpdateChatOnlineMemberCount
import io.xbot.tdlib.api.UpdateNewChat
import io.xbot.tdlib.api.UpdateUser
import io.xbot.tdlib.api.User
import io.xbot.tdlib.api.UserStatusEmpty
import io.xbot.tdlib.api.UserTypeRegular
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DefaultChatMemberRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-members").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theOnlineCountFollowsTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val members = account.test.chatMemberRepository

        tdLib.sendUpdate(clientOf(account.id), UpdateChatOnlineMemberCount(chatId = CHAT, onlineMemberCount = 12))

        members.onlineMemberCount(CHAT).first { it == 12 }
    }

    @Test
    fun aBannedMemberMovesFromRecentToBanned() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.sendUpdate(clientOf(account.id), UpdateNewChat(chat(CHAT)))
        account.test.peerRepository.chat(CHAT).values().first { it != null }
        tdLib.results[membersPage(SupergroupMembersFilterRecent)] =
            ChatMembers(totalCount = 1, members = [member(ChatMemberStatusMember())])
        tdLib.results[membersPage(SupergroupMembersFilterBanned())] = ChatMembers()
        tdLib.results[GetChatMember(chatId = CHAT, memberId = USER)] = member(ChatMemberStatusBanned())
        val members = account.test.chatMemberRepository

        val recent = members.supergroupMembersContext(CHAT, SupergroupMembersFilterRecent).viewed()
        val banned = members.supergroupMembersContext(CHAT, SupergroupMembersFilterBanned()).viewed()
        recent.state.first { it.items.size == 1 }
        banned.state.first { it.isLoaded }
        tdLib.results[membersPage(SupergroupMembersFilterRecent)] = ChatMembers()
        members.banChatMember(CHAT, USER, bannedUntilDate = 0, revokeMessages = false)

        recent.state.first { it.isLoaded && it.items.isEmpty() }
        assertEquals(0, recent.totalCount)
        banned.state.first { it.items.map(ChatMember::memberId) == [USER] }
        recent.close()
        banned.close()
    }

    @Test
    fun aMemberJoinsASearchListWhenTheirNameMatches() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.sendUpdate(client, UpdateNewChat(chat(CHAT)))
        tdLib.sendUpdate(
            client,
            UpdateUser(
                User(id = 2, firstName = "Иван", lastName = "Петров", status = UserStatusEmpty, type = UserTypeRegular),
            ),
        )
        account.test.peerRepository.user(2).values().first { it != null }
        tdLib.results[membersPage(SupergroupMembersFilterSearch(query = "petr"))] = ChatMembers()
        tdLib.results[membersPage(SupergroupMembersFilterSearch(query = "sidorov"))] = ChatMembers()
        tdLib.results[GetChatMember(chatId = CHAT, memberId = USER)] = member(ChatMemberStatusMember())
        val members = account.test.chatMemberRepository

        val found = members.supergroupMembersContext(CHAT, SupergroupMembersFilterSearch(query = "petr")).viewed()
        val other = members.supergroupMembersContext(CHAT, SupergroupMembersFilterSearch(query = "sidorov")).viewed()
        found.state.first { it.isLoaded }
        other.state.first { it.isLoaded }
        members.setChatMemberStatus(CHAT, USER, ChatMemberStatusMember())

        found.state.first { it.items.map(ChatMember::memberId) == [USER] }
        assertTrue(other.state.value.items.isEmpty())
        found.close()
        other.close()
    }

    private fun membersPage(filter: SupergroupMembersFilter) =
        GetSupergroupMembers(supergroupId = CHAT, filter = filter, limit = 50)

    private fun member(status: ChatMemberStatus) = ChatMember(memberId = USER, status = status)

    private companion object {
        const val CHAT = 5L
        val USER = MessageSenderUser(userId = 2)
    }
}
