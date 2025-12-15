package com.app.taskmanager.db


import java.util.prefs.Preferences
import java.util.Base64
import java.net.InetAddress
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import javax.crypto.spec.GCMParameterSpec

object TokenManager {
    private val prefs = Preferences.userNodeForPackage(TokenManager::class.java)
    private const val TOKEN_KEY = "auth_token"
    private const val USERNAME_KEY = "username"
    private const val USER_EMAIL_KEY = "user_email"
    private const val USERID_KEY = "user_id"

    // ============================================
    // DEVICE ENCRYPTION KEY
    // ============================================

    private fun getDeviceKey(): ByteArray {
        val deviceId = getDeviceIdentifier()
        return MessageDigest.getInstance("SHA-256")
            .digest(deviceId.toByteArray())
            .take(32)
            .toByteArray()
    }

    private fun getDeviceIdentifier(): String {
        return try {
            val hostName = InetAddress.getLocalHost().hostName
            val userName = System.getProperty("user.name")
            "$hostName:$userName"
        } catch (e: Exception) {
            "default:${System.getProperty("user.home")}"
        }
    }

    // ============================================
    // PUBLIC API
    // ============================================

    fun saveToken(token: String, email: String, userId: Long?) {
        try {
            val key = getDeviceKey()

            val encryptedToken = encryptWithKey(token, key)
            val encryptedEmail = encryptWithKey(email, key)
            val encryptedUserId = encryptWithKey(userId.toString(), key)

            prefs.put(TOKEN_KEY, encryptedToken)
            prefs.put(USER_EMAIL_KEY, encryptedEmail)
            prefs.put(USERID_KEY, encryptedUserId)
            prefs.flush()

            println("Token and email saved (encrypted)")
        } catch (e: Exception) {
            println(" Error saving token: ${e.message}")
            e.printStackTrace()
            throw e
        }
    }
    fun saveUsername(username: String?) {
        try {
            val key = getDeviceKey()

            val username = encryptWithKey(username, key)

            prefs.put(USERNAME_KEY, username)
            prefs.flush()

            println("Username saved (encrypted)")
        } catch (e: Exception) {
            println(" Error saving username: ${e.message}")
            e.printStackTrace()
            throw e
        }
    }

    fun saveEmail(email: String?) {
        try {
            val key = getDeviceKey()

            val encrypted = encryptWithKey(email, key)

            prefs.put(USER_EMAIL_KEY, encrypted)
            prefs.flush()

            println("Email saved (encrypted)")
        } catch (e: Exception) {
            println("Error saving email: ${e.message}")
            e.printStackTrace()
            throw e
        }
    }


    fun getToken(): String? {
        return try {
            val encrypted = prefs.get(TOKEN_KEY, null) ?: return null
            val key = getDeviceKey()
            decryptWithKey(encrypted, key)
        } catch (e: Exception) {
            println(" Error getting token: ${e.message}")
            null
        }
    }

    fun getEmail(): String? {
        return try {
            val encrypted = prefs.get(USER_EMAIL_KEY, null) ?: return null
            val key = getDeviceKey()
            decryptWithKey(encrypted, key)
        } catch (e: Exception) {
            println(" Error getting email: ${e.message}")
            null
        }
    }

    fun getUsername(): String? {
        return try {
            val encrypted = prefs.get(USERNAME_KEY, null) ?: return null
            val key = getDeviceKey()
            decryptWithKey(encrypted, key)
        } catch (e: Exception) {
            println("Error getting username: ${e.message}")
            null
        }
    }

    fun getUserId(): String? {
        return try {
            val encrypted = prefs.get(USERID_KEY, null) ?: return null
            val key = getDeviceKey()
            decryptWithKey(encrypted, key)
        } catch (e: Exception) {
            println("Error getting username: ${e.message}")
            null
        }
    }




    fun clearToken() {
        try {
            prefs.remove(TOKEN_KEY)
            prefs.remove(USER_EMAIL_KEY)
            prefs.remove(USERNAME_KEY)
            prefs.flush()
            println(" Token and email cleared")
        } catch (e: Exception) {
            println(" Error clearing token: ${e.message}")
            e.printStackTrace()
        }
    }

    // ============================================
    // ENCRYPTION (AES/GCM)
    // ============================================

    @Suppress("GetInstance")
    private fun encryptWithKey(data: String?, key: ByteArray): String {
        val secretKey = SecretKeySpec(key, "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)

        val iv = cipher.iv
        val encryptedBytes = cipher.doFinal(data?.toByteArray(Charsets.UTF_8))

        val combined = iv + encryptedBytes
        return Base64.getEncoder().encodeToString(combined)
    }

    @Suppress("GetInstance")
    private fun decryptWithKey(encryptedData: String, key: ByteArray): String {
        val secretKey = SecretKeySpec(key, "AES")
        val combined = Base64.getDecoder().decode(encryptedData)

        val iv = combined.take(12).toByteArray()
        val ciphertext = combined.drop(12).toByteArray()

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val gcmSpec = GCMParameterSpec(128, iv)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec)

        val decryptedBytes = cipher.doFinal(ciphertext)
        return String(decryptedBytes, Charsets.UTF_8)
    }
}