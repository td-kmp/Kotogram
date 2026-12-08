package com.xbot.kotogram.feature.auth.impl.screen.phone

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.xbot.kotogram.core.telegram.account.AccountRepository
import com.xbot.kotogram.core.telegram.auth.UnauthorizedAuthRepository
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.localization.CountryRepository
import com.xbot.kotogram.feature.auth.impl.extensions.acceptsPhoneNumber
import com.xbot.kotogram.feature.auth.impl.extensions.localizedMessage
import com.xbot.kotogram.feature.auth.impl.model.EnteredPhoneNumber
import com.xbot.kotogram.feature.auth.impl.model.LoginEntry
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import io.xbot.tdlib.api.AuthorizationStateWaitOtherDeviceConfirmation
import io.xbot.tdlib.api.AuthorizationStateWaitPhoneNumber
import io.xbot.tdlib.api.CountryInfo
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@AssistedInject
internal class PhoneViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    private val loginEntry: LoginEntry,
    private val countryRepository: CountryRepository,
    private val authRepository: UnauthorizedAuthRepository,
    private val accountRepository: AccountRepository,
) : ViewModel() {

    private val pending = loginEntry.pendingPhoneNumber.getAndUpdate { null }

    @OptIn(SavedStateHandleSaveableApi::class)
    val phoneNumber by savedStateHandle.saveable(saver = TextFieldState.Saver) {
        TextFieldState(pending?.let { it.callingCode + it.number }.orEmpty())
    }

    val state: StateFlow<PhoneScreenState>
        field = MutableStateFlow(
            PhoneScreenState(
                country = pending?.country,
                callingCode = pending?.callingCode.orEmpty(),
                number = pending?.number.orEmpty(),
                isSubmitting = pending != null,
            ),
        )

    init {
        viewModelScope.launch {
            coroutineScope {
                launch { loadCountries() }
                launch { followInput() }
                if (pending != null) {
                    launch {
                        authRepository.authorizationState.first {
                            it == AuthorizationStateWaitPhoneNumber
                        }
                        submit(pending)
                    }
                }
                authRepository.authorizationState.collect { authState ->
                    val isAccepting = authState.acceptsPhoneNumber ||
                        authState is AuthorizationStateWaitOtherDeviceConfirmation
                    state.update { it.copy(isAcceptingNumber = isAccepting) }
                }
            }
        }
    }

    private suspend fun loadCountries() {
        val countries = countryRepository.getCountriesList().getOrNull().orEmpty()
            .filterNot { it.isHidden }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        state.update { it.copy(countries = countries) }
        if (phoneNumber.text.isEmpty()) {
            val detected = countryRepository.getCountryCode().getOrNull()
            countries.firstOrNull { it.countryCode == detected }?.let(::selectCountry)
        }
    }

    private suspend fun followInput() = coroutineScope {
        val digits = snapshotFlow { phoneNumber.text.toString() }
        launch { digits.drop(1).collect { state.update { it.copy(error = null) } } }
        digits.collectLatest { describe(it) }
    }

    private suspend fun describe(digits: String) {
        val info = digits.takeIf { it.isNotEmpty() }
            ?.let { countryRepository.getPhoneNumberInfo(it).getOrNull() }
        val callingCode = info?.countryCallingCode ?: digits
        val number = digits.removePrefix(callingCode)
        state.update {
            val chosen = it.country?.takeIf { number.isEmpty() && callingCode in it.callingCodes }
            it.copy(
                country = chosen ?: info?.country,
                callingCode = callingCode,
                number = number,
                numberPattern = info?.formattedPhoneNumber.orEmpty(),
            )
        }
    }

    fun onAction(action: PhoneScreenAction) {
        when (action) {
            is OnCountryPickerVisibilityChange -> onCountryPickerVisibilityChange(action.visible)
            is OnCountrySelect -> onCountrySelect(action.country)
            OnSubmit -> onSubmit()
        }
    }

    private fun onCountryPickerVisibilityChange(visible: Boolean) = viewModelScope.launch {
        state.update { it.copy(isCountryPickerVisible = visible) }
    }

    private fun onCountrySelect(country: CountryInfo) = viewModelScope.launch {
        state.update { it.copy(country = country, isCountryPickerVisible = false) }
        selectCountry(country, state.value.number)
    }

    private fun selectCountry(
        country: CountryInfo,
        number: String = "",
    ) {
        phoneNumber.setTextAndPlaceCursorAtEnd(country.callingCodes.firstOrNull().orEmpty() + number)
    }

    private fun onSubmit() = viewModelScope.launch {
        if (!state.value.canSubmit) return@launch
        val phoneNumber = EnteredPhoneNumber(state.value.country, state.value.callingCode, state.value.number)
        val authorizationState = authRepository.authorizationState.first()
        if (authorizationState is AuthorizationStateWaitOtherDeviceConfirmation) {
            state.update { it.copy(isSubmitting = true, error = null) }
            loginEntry.pendingPhoneNumber.value = phoneNumber
            accountRepository.restartAuth()
        } else {
            submit(phoneNumber)
        }
    }

    private suspend fun submit(phoneNumber: EnteredPhoneNumber) {
        state.update { it.copy(isSubmitting = true, error = null) }
        authRepository.setAuthenticationPhoneNumber(phoneNumber.international).fold(
            ifLeft = { error -> state.update { it.copy(isSubmitting = false, error = error.localizedMessage()) } },
            ifRight = { state.update { it.copy(isSubmitting = false, isSubmitted = true) } },
        )
    }

    fun onSubmitShown() = state.update { it.copy(isSubmitted = false) }

    @AssistedFactory
    @ViewModelAssistedFactoryKey(PhoneViewModel::class)
    @ContributesIntoMap(AccountScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): PhoneViewModel = create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): PhoneViewModel
    }
}
