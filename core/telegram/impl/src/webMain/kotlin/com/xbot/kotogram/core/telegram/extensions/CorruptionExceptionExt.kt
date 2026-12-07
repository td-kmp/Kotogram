package com.xbot.kotogram.core.telegram.extensions

import androidx.datastore.core.CorruptionException
import com.xbot.kotogram.core.telegram.account.StorageCipherException
import okio.IOException

// Workaround: DataStore's OPFS storage calls any failed read corruption, a cipher's failure that may pass included.
internal fun CorruptionException.passingFailure(): IOException? = generateSequence(cause) { it.cause }
    .filterIsInstance<StorageCipherException>()
    .firstOrNull { !it.isDataLost }
    ?.let { IOException(it.message, it) }
