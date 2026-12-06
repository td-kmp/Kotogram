package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.KeychainStorageCipher
import com.xbot.kotogram.core.telegram.account.StorageCipher
import org.koin.core.scope.Scope

internal actual fun Scope.platformStorageCipher(): StorageCipher = KeychainStorageCipher()
