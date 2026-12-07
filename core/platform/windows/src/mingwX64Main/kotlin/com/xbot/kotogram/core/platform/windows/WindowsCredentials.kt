package com.xbot.kotogram.core.platform.windows

import com.xbot.kotogram.core.platform.windows.wincred.CREDENTIALW
import com.xbot.kotogram.core.platform.windows.wincred.CRED_PERSIST_LOCAL_MACHINE
import com.xbot.kotogram.core.platform.windows.wincred.CRED_TYPE_GENERIC
import com.xbot.kotogram.core.platform.windows.wincred.CredFree
import com.xbot.kotogram.core.platform.windows.wincred.CredReadW
import com.xbot.kotogram.core.platform.windows.wincred.CredWriteW
import com.xbot.kotogram.core.platform.windows.wincred.PCREDENTIALWVar
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArrayOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.pointed
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.value
import kotlinx.cinterop.wcstr
import platform.windows.DWORD
import platform.windows.ERROR_NOT_FOUND
import platform.windows.GetLastError

class WindowsCredentials(
    val target: String,
) {
    fun read(): String? = memScoped {
        val credential = alloc<PCREDENTIALWVar>()
        if (CredReadW(target, CRED_TYPE_GENERIC.convert(), 0u, credential.ptr) == 0) {
            val error = GetLastError()
            check(error == ERROR_NOT_FOUND.convert<DWORD>()) { "The Credential Manager can't be read: $error" }
            return null
        }
        val found = credential.value ?: return null
        val blob = found.pointed.CredentialBlob?.reinterpret<ByteVar>()?.readBytes(
            found.pointed.CredentialBlobSize.convert(),
        )
        CredFree(found)
        blob?.decodeToString()
    }

    fun write(value: String): Boolean = memScoped {
        val bytes = value.encodeToByteArray()
        val credential = alloc<CREDENTIALW>()
        credential.Type = CRED_TYPE_GENERIC.convert()
        credential.TargetName = target.wcstr.ptr
        credential.UserName = USER.wcstr.ptr
        credential.CredentialBlobSize = bytes.size.convert()
        credential.CredentialBlob = allocArrayOf(bytes).reinterpret()
        credential.Persist = CRED_PERSIST_LOCAL_MACHINE.convert()
        CredWriteW(credential.ptr, 0u) != 0
    }

    private companion object {
        const val USER = "Kotogram"
    }
}
