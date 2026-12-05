package com.xbot.kotogram.core.telegram.account

import io.xbot.tdlib.api.SetTdlibParameters

class InitializationArguments(
    val apiId: Int,
    val apiHash: String,
    val useTestDc: Boolean,
    val systemLanguageCode: String,
    val deviceModel: String,
    val systemVersion: String,
    val applicationVersion: String,
) {
    internal fun parameters(
        databaseDirectory: String,
        filesDirectory: String,
        encryptionKey: ByteArray,
    ) = SetTdlibParameters(
        useTestDc = useTestDc,
        databaseDirectory = databaseDirectory,
        filesDirectory = filesDirectory,
        databaseEncryptionKey = encryptionKey,
        useFileDatabase = true,
        useChatInfoDatabase = true,
        useMessageDatabase = true,
        useSecretChats = true,
        apiId = apiId,
        apiHash = apiHash,
        systemLanguageCode = systemLanguageCode,
        deviceModel = deviceModel,
        systemVersion = systemVersion,
        applicationVersion = applicationVersion,
    )

    internal companion object {
        fun of(
            systemLanguageCode: String,
            deviceModel: String,
            systemVersion: String,
            applicationVersion: String,
        ): InitializationArguments {
            check(TelegramApiConfig.API_ID != 0 && TelegramApiConfig.API_HASH.isNotEmpty()) {
                "Telegram API credentials are missing: set telegram.api.id and telegram.api.hash in local.properties"
            }
            return InitializationArguments(
                apiId = TelegramApiConfig.API_ID,
                apiHash = TelegramApiConfig.API_HASH,
                useTestDc = TelegramApiConfig.USE_TEST_DC,
                systemLanguageCode = systemLanguageCode,
                deviceModel = deviceModel,
                systemVersion = systemVersion,
                applicationVersion = applicationVersion,
            )
        }
    }
}
