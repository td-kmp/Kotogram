package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.KeychainStorageCipher
import com.xbot.kotogram.core.telegram.account.StorageCipher

internal actual fun platformStorageCipher(): StorageCipher = KeychainStorageCipher()
