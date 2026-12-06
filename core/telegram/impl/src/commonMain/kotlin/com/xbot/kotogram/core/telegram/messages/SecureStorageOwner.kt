package com.xbot.kotogram.core.telegram.messages

internal data class SecureStorageOwner(
    val userId: Long,
    val userName: String,
    val now: Long,
) {
    fun newStorage() = SecureStorage(userId = userId, userName = userName, createdAt = now, editedAt = now)

    fun edited(
        storage: SecureStorage,
        botUserId: Long,
        values: Map<String, String>,
    ) = storage.copy(userName = userName, editedAt = now, bots = storage.bots + (botUserId to values))
}
