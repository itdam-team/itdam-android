package com.itdam.app.core.auth

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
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
import platform.darwin.OSStatus

/** iOS Keychain에 보관, 이 기기에서만 읽을 수 있고 백업으로 다른 기기에 옮겨지지 않음 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class KeychainSecureStorage : SecureStorage {
    override suspend fun read(key: String): String? =
        withContext(Dispatchers.Default) {
            memScoped {
                val result = alloc<CFTypeRefVar>()
                val status =
                    withQuery(key, kSecReturnData to kCFBooleanTrue, kSecMatchLimit to kSecMatchLimitOne) { query ->
                        SecItemCopyMatching(query, result.ptr)
                    }
                if (status != errSecSuccess) return@memScoped null
                (CFBridgingRelease(result.value) as? NSData)?.let { data ->
                    NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString()
                }
            }
        }

    override suspend fun write(
        key: String,
        value: String,
    ) {
        withContext(Dispatchers.Default) {
            delete(key)
            val data = CFBridgingRetain(NSString.create(string = value).dataUsingEncoding(NSUTF8StringEncoding))
            try {
                withQuery(
                    key,
                    kSecValueData to data,
                    // 잠금을 한 번 푼 뒤에는 화면이 잠겨 있어도 읽을 수 있음
                    kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly,
                ) { query -> SecItemAdd(query, null) }
            } finally {
                CFRelease(data)
            }
        }
    }

    override suspend fun remove(key: String) {
        withContext(Dispatchers.Default) { delete(key) }
    }

    /** 앱을 만드는 중처럼 기다릴 수 없는 곳에서 삭제, 없는 값이면 아무 일도 하지 않음 */
    fun delete(key: String) {
        withQuery(key) { query -> SecItemDelete(query) }
    }

    private fun withQuery(
        key: String,
        vararg attributes: Pair<CFStringRef?, CFTypeRef?>,
        block: (CFDictionaryRef?) -> OSStatus,
    ): OSStatus {
        val service = CFBridgingRetain(SERVICE)
        val account = CFBridgingRetain(key)
        val query = CFDictionaryCreateMutable(null, 0, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)
        try {
            CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(query, kSecAttrService, service)
            CFDictionaryAddValue(query, kSecAttrAccount, account)
            attributes.forEach { (name, value) -> CFDictionaryAddValue(query, name, value) }
            return block(query)
        } finally {
            CFRelease(query)
            CFRelease(account)
            CFRelease(service)
        }
    }

    private companion object {
        const val SERVICE = "com.itdam.app.secure-storage"
    }
}
