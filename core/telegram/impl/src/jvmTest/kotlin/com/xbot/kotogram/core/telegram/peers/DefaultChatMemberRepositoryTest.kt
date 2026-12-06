package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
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
import kotlin.test.assertTrue

class DefaultChatMemberRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-members").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theOnlineCountFollowsTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val members = account.koinScope.get<ChatMemberRepository>()

        tdLib.sendUpdate(clientOf(account.id), UpdateChatOnlineMemberCount(chatId = CHAT, onlineMemberCount = 12))

        members.onlineMemberCount(CHAT).first { it == 12 }
    }

    @Test
    fun aBannedMemberMovesFromRecentToBanned() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.sendUpdate(clientOf(account.id), UpdateNewChat(chat(CHAT)))
        account.koinScope.get<PeerRepository>().chat(CHAT).first { it != null }
        tdLib.results[membersPage(SupergroupMembersFilterRecent)] =
            ChatMembers(totalCount = 1, members = [member(ChatMemberStatusMember())])
        tdLib.results[membersPage(SupergroupMembersFilterBanned())] = ChatMembers()
        tdLib.results[GetChatMember(chatId = CHAT, memberId = USER)] = member(ChatMemberStatusBanned())
        val members = account.koinScope.get<ChatMemberRepository>()

        watching(members.supergroupMembers(CHAT, SupergroupMembersFilterRecent)) { recent ->
            watching(members.supergroupMembers(CHAT, SupergroupMembersFilterBanned())) { banned ->
                recent.filterNotNull().first { it.isLoaded }
                banned.filterNotNull().first { it.isLoaded }
                members.banChatMember(CHAT, USER, bannedUntilDate = 0, revokeMessages = false)

                recent.filterNotNull().first { it.items.isEmpty() && it.totalCount == 0 }
                banned.filterNotNull().first { it.items.map(ChatMember::memberId) == listOf(USER) }
            }
        }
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
        account.koinScope.get<PeerRepository>().user(2).first { it != null }
        tdLib.results[membersPage(SupergroupMembersFilterSearch(query = "petr"))] = ChatMembers()
        tdLib.results[membersPage(SupergroupMembersFilterSearch(query = "sidorov"))] = ChatMembers()
        tdLib.results[GetChatMember(chatId = CHAT, memberId = USER)] = member(ChatMemberStatusMember())
        val members = account.koinScope.get<ChatMemberRepository>()

        watching(members.supergroupMembers(CHAT, SupergroupMembersFilterSearch(query = "petr"))) { found ->
            watching(members.supergroupMembers(CHAT, SupergroupMembersFilterSearch(query = "sidorov"))) { other ->
                found.filterNotNull().first { it.isLoaded }
                other.filterNotNull().first { it.isLoaded }
                members.setChatMemberStatus(CHAT, USER, ChatMemberStatusMember())

                found.filterNotNull().first { it.items.map(ChatMember::memberId) == listOf(USER) }
                assertTrue(other.value?.items.orEmpty().isEmpty())
            }
        }
    }

    private fun membersPage(filter: SupergroupMembersFilter) =
        GetSupergroupMembers(supergroupId = CHAT, filter = filter, limit = 50)

    private fun member(status: ChatMemberStatus) = ChatMember(memberId = USER, status = status)

    private companion object {
        const val CHAT = 5L
        val USER = MessageSenderUser(userId = 2)
    }
}
