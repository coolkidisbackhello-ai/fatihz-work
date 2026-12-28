package com.fatihz.work.core

import android.content.Context
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.credentials.CreatePublicKeyCredentialRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPublicKeyCredentialOption
import androidx.credentials.PublicKeyCredential
import java.security.SecureRandom

/**
 * Menggunakan Android Credential Manager resmi.
 * Biometric (Fingerprint/Face/Device PIN) HANYA dipakai oleh sistem untuk autentikasi Passkey,
 * BUKAN untuk mengunci aplikasi FATIHZ WORK.
 */
class PasskeyManager(private val context: Context) {

    private val credentialManager = CredentialManager.create(context)

    fun isBiometricOrCredentialReady(): String {
        val bm = BiometricManager.from(context)
        val canAuth = bm.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        return when (canAuth) {
            BiometricManager.BIOMETRIC_SUCCESS -> "Siap (Fingerprint / Face / PIN perangkat)"
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "Belum ada biometrik/kunci layar terdaftar"
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "Gunakan PIN perangkat / Google Password Manager"
            else -> "Status: $canAuth"
        }
    }

    suspend fun registerPasskey(rpId: String, username: String): Result<String> {
        return try {
            val challengeBytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
            val userIdBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val challenge = Base64.encodeToString(challengeBytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
            val userId = Base64.encodeToString(userIdBytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)

            val requestJson = """
                {
                  "challenge": "$challenge",
                  "rp": {"name": "FATIHZ WORK", "id": "$rpId"},
                  "user": {"id": "$userId", "name": "$username", "displayName": "$username"},
                  "pubKeyCredParams": [{"type": "public-key", "alg": -7}, {"type": "public-key", "alg": -257}],
                  "authenticatorSelection": {"residentKey": "preferred", "userVerification": "preferred"},
                  "timeout": 60000
                }
            """.trimIndent()

            val req = CreatePublicKeyCredentialRequest(requestJson)
            val resp = credentialManager.createCredential(context, req)
            Result.success("Passkey terdaftar (${resp.type})")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signInWithPasskey(rpId: String): Result<String> {
        return try {
            val challengeBytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
            val challenge = Base64.encodeToString(challengeBytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
            val optionJson = """
                {
                  "challenge": "$challenge",
                  "rpId": "$rpId",
                  "timeout": 60000,
                  "userVerification": "preferred"
                }
            """.trimIndent()

            val request = GetCredentialRequest(
                listOf(GetPublicKeyCredentialOption(optionJson))
            )
            val result = credentialManager.getCredential(context, request)
            val cred = result.credential
            if (cred is PublicKeyCredential) {
                Result.success("Login Passkey berhasil")
            } else {
                Result.success("Kredensial diterima: ${cred.type}")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
