package com.xbot.kotogram.core.platform.macos

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArrayOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDataCreate
import platform.CoreFoundation.CFDataGetBytePtr
import platform.CoreFoundation.CFDataGetLength
import platform.CoreFoundation.CFDataRef
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringCreateWithCString
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFStringEncodingUTF8
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemUpdate
import platform.Security.errSecDuplicateItem
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

class MacKeychain(
    val service: String,
    val account: String,
) {
    // Adapted from Telegram for iOS's WebAppSecureStorage.getValue: a missing item is none, other failures throw.
    fun read(): String? = memScoped {
        val query = query(kSecReturnData to kCFBooleanTrue, kSecMatchLimit to kSecMatchLimitOne)
        val result = alloc<CFTypeRefVar>()
        val status = SecItemCopyMatching(query, result.ptr)
        CFRelease(query)
        if (status == errSecItemNotFound) return null
        check(status == errSecSuccess) { "The Keychain can't be read: $status" }
        val data: CFDataRef = checkNotNull(result.value) { "The Keychain gave no data" }.reinterpret()
        val bytes = CFDataGetBytePtr(data)?.reinterpret<ByteVar>()?.readBytes(CFDataGetLength(data).convert())
        CFRelease(data)
        bytes?.decodeToString()
    }

    // Adapted from Telegram for iOS's WebAppSecureStorage.setValue: an item is updated in place, never deleted first.
    fun write(value: String): Boolean = memScoped {
        val bytes = value.encodeToByteArray()
        val data = CFDataCreate(null, allocArrayOf(bytes).reinterpret(), bytes.size.convert())
        val item = query(kSecValueData to data, kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
        var status = SecItemAdd(item, null)
        CFRelease(item)
        if (status == errSecDuplicateItem) {
            val existing = query()
            val changes = dictionary(kSecValueData to data)
            status = SecItemUpdate(existing, changes)
            CFRelease(changes)
            CFRelease(existing)
        }
        CFRelease(data)
        status == errSecSuccess
    }

    private fun query(vararg attributes: Pair<CFTypeRef?, CFTypeRef?>): CFMutableDictionaryRef? {
        val serviceName = CFStringCreateWithCString(null, service, kCFStringEncodingUTF8)
        val accountName = CFStringCreateWithCString(null, account, kCFStringEncodingUTF8)
        val query = dictionary(
            kSecClass to kSecClassGenericPassword,
            kSecAttrService to serviceName,
            kSecAttrAccount to accountName,
            *attributes,
        )
        CFRelease(serviceName)
        CFRelease(accountName)
        return query
    }

    private fun dictionary(vararg entries: Pair<CFTypeRef?, CFTypeRef?>): CFMutableDictionaryRef? {
        val dictionary =
            CFDictionaryCreateMutable(null, 0, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)
        for (entry in entries) CFDictionaryAddValue(dictionary, entry.first, entry.second)
        return dictionary
    }
}
