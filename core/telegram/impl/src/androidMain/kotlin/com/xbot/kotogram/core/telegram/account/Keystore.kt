package com.xbot.kotogram.core.telegram.account

import java.io.IOException
import java.security.GeneralSecurityException
import java.security.ProviderException

// Workaround: the Keystore fails with checked and unchecked exceptions alike, and any of them may pass.
@Suppress("ThrowsCount")
internal inline fun <T> keystore(
    failure: String,
    block: () -> T,
): T = try {
    block()
} catch (e: GeneralSecurityException) {
    throw StorageCipherException(failure, e)
} catch (e: ProviderException) {
    throw StorageCipherException(failure, e)
} catch (e: IOException) {
    throw StorageCipherException(failure, e)
}
