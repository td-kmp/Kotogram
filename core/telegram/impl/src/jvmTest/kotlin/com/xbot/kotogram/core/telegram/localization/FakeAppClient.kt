package com.xbot.kotogram.core.telegram.localization

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.AppClient
import io.xbot.tdlib.api.DeleteLanguagePack
import io.xbot.tdlib.api.GetLanguagePackInfo
import io.xbot.tdlib.api.GetLanguagePackStrings
import io.xbot.tdlib.api.GetLocalizationTargetInfo
import io.xbot.tdlib.api.LanguagePackInfo
import io.xbot.tdlib.api.LanguagePackString
import io.xbot.tdlib.api.LanguagePackStrings
import io.xbot.tdlib.api.LocalizationTargetInfo
import io.xbot.tdlib.api.Ok
import io.xbot.tdlib.api.TdFunction
import io.xbot.tdlib.api.TdObject
import kotlinx.coroutines.CompletableDeferred

internal class FakeAppClient(
    var infos: Map<String, LanguagePackInfo> = emptyMap(),
    var packs: Map<String, List<LanguagePackString>> = emptyMap(),
    var serverInfos: List<LanguagePackInfo> = emptyList(),
) : AppClient {
    val requests = mutableListOf<TdFunction<*>>()

    var started = CompletableDeferred(Unit)

    @Suppress("UNCHECKED_CAST")
    override suspend fun <R : TdObject> send(function: TdFunction<R>): Either<TelegramError, R> {
        requests += function
        started.await()
        val answer: TdObject? = when (function) {
            is GetLanguagePackInfo -> infos[function.languagePackId]

            is GetLanguagePackStrings -> packs[function.languagePackId]?.let(::LanguagePackStrings)

            is GetLocalizationTargetInfo -> LocalizationTargetInfo(
                languagePacks = if (function.onlyLocal) infos.values.toList() else serverInfos,
            )

            is DeleteLanguagePack -> Ok.takeIf { packs.containsKey(function.languagePackId) }?.also {
                packs = packs - function.languagePackId
            }

            else -> error("Unexpected $function")
        }
        return answer?.let { (it as R).right() } ?: TelegramError.NotFound.left()
    }
}
