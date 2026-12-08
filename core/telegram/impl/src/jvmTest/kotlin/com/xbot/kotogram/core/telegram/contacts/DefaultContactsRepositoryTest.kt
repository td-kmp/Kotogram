package com.xbot.kotogram.core.telegram.contacts

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.GetContacts
import io.xbot.tdlib.api.UpdateUser
import io.xbot.tdlib.api.User
import io.xbot.tdlib.api.UserStatusEmpty
import io.xbot.tdlib.api.UserTypeRegular
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test

class DefaultContactsRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-contacts").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theContactsAreTheStoresUsersMarkedSo() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        awaitCondition { GetContacts in tdLib.requestsOf(client) }
        val contacts = account.test.contactsRepository.contacts

        tdLib.sendUpdate(client, UpdateUser(user(2, isContact = true)))
        tdLib.sendUpdate(client, UpdateUser(user(3, isContact = false)))
        contacts.first { users -> users.map { it.id } == listOf(2L) }

        tdLib.sendUpdate(client, UpdateUser(user(2, isContact = false)))
        contacts.first { it.isEmpty() }
    }

    private fun user(
        id: Long,
        isContact: Boolean,
    ) = User(id = id, isContact = isContact, status = UserStatusEmpty, type = UserTypeRegular)
}
