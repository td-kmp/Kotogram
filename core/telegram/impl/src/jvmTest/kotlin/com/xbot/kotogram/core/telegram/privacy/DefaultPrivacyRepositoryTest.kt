package com.xbot.kotogram.core.telegram.privacy

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.account.values
import io.xbot.tdlib.api.GetReadDatePrivacySettings
import io.xbot.tdlib.api.GetUserPrivacySettingRules
import io.xbot.tdlib.api.ReadDatePrivacySettings
import io.xbot.tdlib.api.UpdateUserPrivacySettingRules
import io.xbot.tdlib.api.UserPrivacySettingRuleAllowAll
import io.xbot.tdlib.api.UserPrivacySettingRuleAllowContacts
import io.xbot.tdlib.api.UserPrivacySettingRules
import io.xbot.tdlib.api.UserPrivacySettingShowStatus
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test

class DefaultPrivacyRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-privacy").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun rulesAreAskedThenFollowTdlibAndThisAccount() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[GetUserPrivacySettingRules(UserPrivacySettingShowStatus)] = rules(UserPrivacySettingRuleAllowAll)
        val privacy = account.test.privacyRepository

        watching(privacy.userPrivacySettingRules(UserPrivacySettingShowStatus).values()) { rules ->
            rules.first { it == rules(UserPrivacySettingRuleAllowAll) }
            tdLib.sendUpdate(
                client,
                UpdateUserPrivacySettingRules(UserPrivacySettingShowStatus, rules(UserPrivacySettingRuleAllowContacts)),
            )
            rules.first { it == rules(UserPrivacySettingRuleAllowContacts) }
            privacy.setUserPrivacySettingRules(UserPrivacySettingShowStatus, rules(UserPrivacySettingRuleAllowAll))

            rules.first { it == rules(UserPrivacySettingRuleAllowAll) }
        }
    }

    @Test
    fun aSettingIsAskedOnceAndKeepsThisAccountsChange() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetReadDatePrivacySettings] = ReadDatePrivacySettings(showReadDate = true)
        val privacy = account.test.privacyRepository

        watching(privacy.readDatePrivacySettings().values()) { settings ->
            settings.first { it?.showReadDate == true }
            privacy.setReadDatePrivacySettings(ReadDatePrivacySettings(showReadDate = false))

            settings.first { it?.showReadDate == false }
        }
    }

    private fun rules(rule: io.xbot.tdlib.api.UserPrivacySettingRule) = UserPrivacySettingRules(rules = [rule])
}
