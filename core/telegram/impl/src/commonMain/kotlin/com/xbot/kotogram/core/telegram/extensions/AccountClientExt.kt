package com.xbot.kotogram.core.telegram.extensions

import arrow.core.Either
import arrow.core.left
import arrow.core.raise.either
import arrow.core.right
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.localization.SuggestedLocalizationInfo
import com.xbot.kotogram.core.telegram.store.AccountClient
import io.xbot.tdlib.TdLibUnavailableException
import io.xbot.tdlib.api.GetLanguagePackStrings
import io.xbot.tdlib.api.GetLocalizationTargetInfo
import io.xbot.tdlib.api.TdFunction
import io.xbot.tdlib.api.TdObject
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.client.TdException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.serialization.SerializationException

internal inline fun <reified T : Update> AccountClient.updatesOf(): Flow<T> = updates.filterIsInstance<T>()

suspend fun <R : TdObject> AccountClient.request(function: TdFunction<R>): Either<TelegramError, R> = try {
    send(function).right()
} catch (e: TdException) {
    e.error.toTelegramError().left()
} catch (e: TdLibUnavailableException) {
    TelegramError.Unavailable(e.message.orEmpty()).left()
} catch (e: SerializationException) {
    TelegramError.Unavailable("TDLib's answer can't be decoded: ${e.message}").left()
}

internal suspend fun <R : TdObject> AccountClient.executeRequest(function: TdFunction<R>): Either<TelegramError, R> =
    try {
        execute(function).right()
    } catch (e: TdException) {
        e.error.toTelegramError().left()
    } catch (e: TdLibUnavailableException) {
        TelegramError.Unavailable(e.message.orEmpty()).left()
    } catch (e: SerializationException) {
        TelegramError.Unavailable("TDLib's answer can't be decoded: ${e.message}").left()
    }

// Adapted from TelegramCore's _internal_suggestedLocalizationInfo: every language, and the asked keys in that one.
internal suspend fun AccountClient.suggestedLocalizationInfo(
    languagePackId: String,
    extractKeys: List<String>,
): Either<TelegramError, SuggestedLocalizationInfo> = coroutineScope {
    val languages = async { request(GetLocalizationTargetInfo(onlyLocal = false)) }
    val strings = async { request(GetLanguagePackStrings(languagePackId = languagePackId, keys = extractKeys)) }
    either {
        SuggestedLocalizationInfo(
            languagePackId = languagePackId,
            extractedEntries = strings.await().bind().toMap(),
            availableLocalizations = languages.await().bind().languagePacks,
        )
    }
}
