package com.xbot.kotogram.core.telegram.localization

import com.xbot.kotogram.core.telegram.account.TdlibOptions
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.di.TelegramDataDirectory
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.OptionValue
import io.xbot.tdlib.api.OptionValueEmpty
import io.xbot.tdlib.api.OptionValueString
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Adapted from Telegram X's Tdlib.updateLanguageParameters: every instance takes the app's pack.
@Inject
@SingleIn(AccountScope::class)
@ContributesIntoSet(AccountScope::class, binding = binding<TdlibOptions>())
class LocalizationOptions(
    @TelegramDataDirectory dataDirectory: String,
    localizations: DefaultLocalizationRepository,
) : TdlibOptions {
    private val databasePath = "$dataDirectory/langpack"

    override val options: Flow<Map<String, OptionValue>> = localizations.languagePackId.map { languagePackId ->
        mapOf(
            "localization_target" to OptionValueString(LOCALIZATION_TARGET),
            "language_pack_database_path" to OptionValueString(databasePath),
            // Workaround: TDLib keeps the last pack in its binlog, so English has to clear it.
            "language_pack_id" to if (languagePackId.isEmpty()) OptionValueEmpty else OptionValueString(languagePackId),
        )
    }
}
