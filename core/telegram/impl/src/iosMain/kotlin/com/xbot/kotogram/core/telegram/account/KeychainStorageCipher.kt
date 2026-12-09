package com.xbot.kotogram.core.telegram.account

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.MemScope
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArrayOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.value
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import platform.CoreFoundation.CFDataCreate
import platform.CoreFoundation.CFDataGetBytePtr
import platform.CoreFoundation.CFDataGetLength
import platform.CoreFoundation.CFDataRef
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFErrorRefVar
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFNumberCreate
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFNumberIntType
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Security.SecItemCopyMatching
import platform.Security.SecKeyCopyPublicKey
import platform.Security.SecKeyCreateDecryptedData
import platform.Security.SecKeyCreateEncryptedData
import platform.Security.SecKeyCreateRandomKey
import platform.Security.SecKeyRef
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrApplicationTag
import platform.Security.kSecAttrIsPermanent
import platform.Security.kSecAttrKeySizeInBits
import platform.Security.kSecAttrKeyType
import platform.Security.kSecAttrKeyTypeECSECPrimeRandom
import platform.Security.kSecClass
import platform.Security.kSecClassKey
import platform.Security.kSecKeyAlgorithmECIESEncryptionCofactorVariableIVX963SHA256AESGCM
import platform.Security.kSecPrivateKeyAttrs
import platform.Security.kSecReturnRef

// Adapted from Apple's "Using Keys for Encryption": ECIES with AES-GCM by an EC key kept in the Keychain.
@OptIn(ExperimentalForeignApi::class)
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class KeychainStorageCipher : StorageCipher {
    private val mutex = Mutex()

    override suspend fun isAvailable(): Boolean = true

    override suspend fun encrypt(plaintext: ByteArray): ByteArray = mutex.withLock {
        memScoped {
            val privateKey = privateKey()
            val publicKey = SecKeyCopyPublicKey(privateKey)
            CFRelease(privateKey)
            val error = alloc<CFErrorRefVar>()
            val input = data(plaintext)
            val sealed = SecKeyCreateEncryptedData(publicKey, ALGORITHM, input, error.ptr)
            CFRelease(input)
            publicKey?.let(::CFRelease)
            error.value?.let(::CFRelease)
            bytes(sealed ?: throw StorageCipherException("A storage can't be encrypted"))
        }
    }

    override suspend fun decrypt(ciphertext: ByteArray): ByteArray = mutex.withLock {
        memScoped {
            val privateKey = privateKey()
            val error = alloc<CFErrorRefVar>()
            val input = data(ciphertext)
            val opened = SecKeyCreateDecryptedData(privateKey, ALGORITHM, input, error.ptr)
            CFRelease(input)
            CFRelease(privateKey)
            error.value?.let(::CFRelease)
            bytes(opened ?: throw StorageCipherException("A storage doesn't open with its key", isDataLost = true))
        }
    }

    // Workaround: only a key the Keychain doesn't have is made; one it can't give now must not be replaced.
    private fun MemScope.privateKey(): SecKeyRef {
        val tag = data(TAG.encodeToByteArray())
        try {
            val query = dictionary(
                kSecClass to kSecClassKey,
                kSecAttrApplicationTag to tag,
                kSecAttrKeyType to kSecAttrKeyTypeECSECPrimeRandom,
                kSecReturnRef to kCFBooleanTrue,
            )
            val found = alloc<CFTypeRefVar>()
            val status = SecItemCopyMatching(query, found.ptr)
            CFRelease(query)
            if (status == errSecItemNotFound) return created(tag)
            val key = found.value?.reinterpret<cnames.structs.__SecKey>()
            return key.takeIf { status == errSecSuccess }
                ?: throw StorageCipherException("The Keychain can't give the storage key: $status")
        } finally {
            CFRelease(tag)
        }
    }

    private fun MemScope.created(tag: CFDataRef?): SecKeyRef {
        val size = alloc<IntVar>().apply { value = KEY_BITS }
        val bits = CFNumberCreate(null, kCFNumberIntType, size.ptr)
        val privateAttributes = dictionary(
            kSecAttrIsPermanent to kCFBooleanTrue,
            kSecAttrApplicationTag to tag,
            kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly,
        )
        val attributes = dictionary(
            kSecAttrKeyType to kSecAttrKeyTypeECSECPrimeRandom,
            kSecAttrKeySizeInBits to bits,
            kSecPrivateKeyAttrs to privateAttributes,
        )
        val error = alloc<CFErrorRefVar>()
        val created = SecKeyCreateRandomKey(attributes, error.ptr)
        CFRelease(attributes)
        CFRelease(privateAttributes)
        CFRelease(bits)
        error.value?.let(::CFRelease)
        return created ?: throw StorageCipherException("The Keychain didn't make the storage key")
    }

    private fun MemScope.data(bytes: ByteArray): CFDataRef? =
        CFDataCreate(null, allocArrayOf(bytes).reinterpret(), bytes.size.convert())

    private fun bytes(data: CFDataRef): ByteArray {
        val bytes = CFDataGetBytePtr(data)?.reinterpret<ByteVar>()?.readBytes(CFDataGetLength(data).convert())
        CFRelease(data)
        return bytes ?: ByteArray(0)
    }

    private fun dictionary(vararg entries: Pair<CFTypeRef?, CFTypeRef?>): CFMutableDictionaryRef? {
        val dictionary =
            CFDictionaryCreateMutable(null, 0, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)
        for (entry in entries) CFDictionaryAddValue(dictionary, entry.first, entry.second)
        return dictionary
    }

    private companion object {
        const val TAG = "com.xbot.kotogram.bot-storage"
        const val KEY_BITS = 256
        val ALGORITHM = kSecKeyAlgorithmECIESEncryptionCofactorVariableIVX963SHA256AESGCM
    }
}
