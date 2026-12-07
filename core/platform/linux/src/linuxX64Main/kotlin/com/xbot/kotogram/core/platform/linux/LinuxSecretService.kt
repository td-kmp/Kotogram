package com.xbot.kotogram.core.platform.linux

import com.xbot.kotogram.core.platform.linux.secret.ktg_secret_lookup
import com.xbot.kotogram.core.platform.linux.secret.ktg_secret_store
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import kotlinx.cinterop.value
import platform.posix.free

class LinuxSecretService(
    val name: String,
    val label: String,
) {
    fun isAvailable(): Boolean = memScoped {
        val failed = alloc<IntVar>()
        ktg_secret_lookup(name, failed.ptr)?.let(::free)
        failed.value == 0
    }

    fun read(): String? = memScoped {
        val failed = alloc<IntVar>()
        val found = ktg_secret_lookup(name, failed.ptr)
        val value = found?.toKString()
        free(found)
        check(failed.value == 0) { "The Secret Service can't be read" }
        value
    }

    fun write(value: String): Boolean = ktg_secret_store(name, label, value) != 0
}
