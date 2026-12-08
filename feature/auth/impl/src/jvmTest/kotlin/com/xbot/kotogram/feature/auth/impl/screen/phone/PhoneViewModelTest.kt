package com.xbot.kotogram.feature.auth.impl.screen.phone

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import arrow.core.left
import com.xbot.kotogram.core.telegram.auth.AuthorizationCodeRequestError
import com.xbot.kotogram.feature.auth.impl.FakeAccountRepository
import com.xbot.kotogram.feature.auth.impl.FakeCountryRepository
import com.xbot.kotogram.feature.auth.impl.FakeUnauthorizedAuthRepository
import com.xbot.kotogram.feature.auth.impl.extensions.localizedMessage
import com.xbot.kotogram.feature.auth.impl.model.EnteredPhoneNumber
import com.xbot.kotogram.feature.auth.impl.model.LoginEntry
import com.xbot.kotogram.feature.auth.impl.model.LoginFlow
import io.xbot.tdlib.api.AuthorizationStateWaitOtherDeviceConfirmation
import io.xbot.tdlib.api.CountryInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PhoneViewModelTest {
    private val russia = country(code = "RU", name = "Russia", callingCode = "7")
    private val uzbekistan = country(code = "UZ", name = "Uzbekistan", callingCode = "998")

    private val loginEntry = LoginEntry(LoginFlow.QrCodeFirst)
    private val repository = FakeUnauthorizedAuthRepository()
    private val accounts = FakeAccountRepository(repository)
    private val entered = EnteredPhoneNumber(
        country = uzbekistan,
        callingCode = "998",
        number = "901234567",
    )

    @Test
    fun aNumberDuringQrConfirmationGoesToTheNextAccount() = runTest {
        repository.authorizationState.value =
            AuthorizationStateWaitOtherDeviceConfirmation(link = "tg://login")
        phoneScreen(
            { phoneNumber.setTextAndPlaceCursorAtEnd(entered.callingCode + entered.number) },
            { onAction(PhoneScreenAction.OnSubmit) },
        )
        assertEquals(1, accounts.restarts)
        assertEquals(entered, loginEntry.pendingPhoneNumber.value)
        assertTrue(repository.phoneNumbers.isEmpty())
    }

    @Test
    fun theNextAccountSendsThePendingNumber() = runTest {
        loginEntry.pendingPhoneNumber.value = entered
        val state = phoneScreen()
        assertEquals([entered.international], repository.phoneNumbers)
        assertNull(loginEntry.pendingPhoneNumber.value)
        assertEquals(entered.number, state.number)
        assertEquals(uzbekistan, state.country)
    }

    @Test
    fun thePendingNumberIsOnScreenFromTheStart() = runTest {
        loginEntry.pendingPhoneNumber.value = entered
        val viewModel =
            PhoneViewModel(SavedStateHandle(), loginEntry, FakeCountryRepository([russia]), repository, accounts)
        val initial = viewModel.state.value
        assertEquals(uzbekistan, initial.country)
        assertEquals(entered.callingCode + entered.number, viewModel.phoneNumber.text.toString())
        assertTrue(initial.isSubmitting)
    }

    @Test
    fun aRejectedPendingNumberStaysOnScreen() = runTest {
        loginEntry.pendingPhoneNumber.value = entered
        repository.phoneNumberResult = AuthorizationCodeRequestError.InvalidPhoneNumber.left()
        val state = phoneScreen()
        assertEquals(AuthorizationCodeRequestError.InvalidPhoneNumber.localizedMessage(), state.error)
        assertEquals(entered.callingCode, state.callingCode)
        assertEquals(entered.number, state.number)
    }

    @Test
    fun tdlibSplitsTheDigitsIntoCallingCodeAndNumber() = runTest {
        val state = phoneScreen({ phoneNumber.setTextAndPlaceCursorAtEnd("998901234") })
        assertEquals("998", state.callingCode)
        assertEquals("901234", state.number)
        assertEquals(uzbekistan, state.country)
    }

    @Test
    fun aNumberOfNoCountryIsNotSent() = runTest {
        val state = phoneScreen(
            { phoneNumber.setTextAndPlaceCursorAtEnd("2025550123") },
            { onAction(PhoneScreenAction.OnSubmit) },
        )
        assertEquals(false, state.canSubmit)
        assertEquals([], repository.phoneNumbers)
    }

    @Test
    fun aChosenCountryReplacesTheCallingCodeAndKeepsTheNumber() = runTest {
        val state = phoneScreen(
            { phoneNumber.setTextAndPlaceCursorAtEnd("998901234") },
            { onAction(PhoneScreenAction.OnCountrySelect(russia)) },
        )
        assertEquals("7901234", phoneNumber(state))
        assertEquals(russia, state.country)
    }

    private fun phoneNumber(state: PhoneScreenState) = state.callingCode + state.number

    private suspend fun TestScope.phoneScreen(vararg steps: PhoneViewModel.() -> Unit): PhoneScreenState {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = PhoneViewModel(
                SavedStateHandle(),
                loginEntry,
                FakeCountryRepository([russia, uzbekistan]),
                repository,
                accounts,
            )
            runCurrent()
            steps.forEach { step ->
                viewModel.step()
                // Workaround: no Compose frame here to send the edits to snapshotFlow.
                Snapshot.sendApplyNotifications()
                runCurrent()
                Snapshot.sendApplyNotifications()
                runCurrent()
            }
            return viewModel.state.value.also { viewModel.viewModelScope.cancel() }
        } finally {
            Dispatchers.resetMain()
        }
    }

    private fun country(
        code: String,
        name: String,
        callingCode: String,
    ) = CountryInfo(
        countryCode = code,
        name = name,
        englishName = name,
        flagEmoji = "",
        isHidden = false,
        callingCodes = [callingCode],
    )
}
