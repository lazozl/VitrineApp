package com.example.vitrine.utils

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import android.util.Base64
import com.example.vitrine.data.model.AuthResponse
import com.example.vitrine.data.model.AuthUser
import com.google.gson.Gson
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import com.example.vitrine.data.api.ApiClient
import com.example.vitrine.data.model.RefreshRequest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SessionManager(context: Context) {

    private val file = File(context.noBackupFilesDir, "vitrine_session")
    private val sessionFile = AtomicFile(file)
    private val gson = Gson()
    private val keyAlias = "VitrineSessionKey"
    companion object {
        private val refreshLock = Mutex()
        private val sessionFileLock = Any()
    }

    data class Session(
        val accessToken: String,
        val refreshToken: String,
        val expiresAt: Long,
        val userId: String,
        val email: String,
        val fullName: String,
        val groupCode: String,
        val phone: String? = null
    )

    private fun getKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore")
        keyStore.load(null)

        val key = keyStore.getKey(keyAlias, null) as? SecretKey
        if (key != null) return key

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )

        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()

        generator.init(spec)
        return generator.generateKey()
    }

    fun saveSession(response: AuthResponse): Boolean {
        val user = response.user ?: return false
        val access = response.accessToken ?: return false
        val refresh = response.refreshToken ?: return false
        val expires = response.expiresIn ?: return false

        if (access.isBlank() || refresh.isBlank() || expires <= 0)
            return false

        val session = Session(
            access,
            refresh,
            System.currentTimeMillis() + expires * 1000,
            user.id,
            user.email.orEmpty(),
            user.userMetadata?.fullName.orEmpty(),
            user.userMetadata?.groupCode.orEmpty(),
            user.userMetadata?.phone
        )

        return writeSession(session)
    }

    fun updateProfile(user: AuthUser): Boolean = synchronized(sessionFileLock) {
        val session = getSession() ?: return@synchronized false
        if (session.userId != user.id) return@synchronized false
        val metadata = user.userMetadata ?: return@synchronized false

        writeSession(
            session.copy(fullName = metadata.fullName.orEmpty(), phone = metadata.phone)
        )
    }

    private fun writeSession(session: Session): Boolean = synchronized(sessionFileLock) {
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getKey())

            val json = gson.toJson(session)
            val encrypted = cipher.doFinal(json.toByteArray(Charsets.UTF_8))

            val stream = sessionFile.startWrite()
            try {
                stream.write("${encode(cipher.iv)}:${encode(encrypted)}".toByteArray(Charsets.UTF_8))
                sessionFile.finishWrite(stream)
            } catch (e: Exception) {
                sessionFile.failWrite(stream)
                return@synchronized false
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    fun getSession(): Session? = synchronized(sessionFileLock) {
        try {
            val parts = String(sessionFile.readFully(), Charsets.UTF_8).split(":", limit = 2)
            if (parts.size != 2) return@synchronized null

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                getKey(),
                GCMParameterSpec(128, decode(parts[0]))
            )

            val data = cipher.doFinal(decode(parts[1]))
            gson.fromJson(String(data, Charsets.UTF_8), Session::class.java)
        } catch (e: Exception) {
            null
        }
    }

    fun getAccessToken(): String? {
        val session = getSession() ?: return null

        if (System.currentTimeMillis() >= session.expiresAt)
            return null

        return session.accessToken
    }

    fun getRefreshToken(): String? = getSession()?.refreshToken

    suspend fun refreshSession(): Boolean = refreshLock.withLock {
        if (isLoggedIn()) return@withLock true

        val token = getRefreshToken() ?: return@withLock false

        val response = ApiClient.service.refresh(
            RefreshRequest(token)
        )

        synchronized(sessionFileLock) {
            if (getRefreshToken() != token) return@synchronized isLoggedIn()
            val auth = response.body()
            if (response.isSuccessful && auth != null) {
                saveSession(auth)
            } else {
                if (response.code() == 400 || response.code() == 401) clearSession()
                false
            }
        }
    }


    fun isLoggedIn(): Boolean = !getAccessToken().isNullOrBlank()

    fun clearSession(): Boolean = synchronized(sessionFileLock) {
        sessionFile.delete()
        !file.exists()
    }

    private fun encode(data: ByteArray): String =
        Base64.encodeToString(data, Base64.NO_WRAP)

    private fun decode(data: String): ByteArray =
        Base64.decode(data, Base64.NO_WRAP)
}
