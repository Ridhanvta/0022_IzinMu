package com.example.izinmu.repositori

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SesiIzinMu(context: Context) {
    private val prefs = context.getSharedPreferences("izinmu_secure_session", Context.MODE_PRIVATE)
    private val legacyPrefs = context.getSharedPreferences("izinmu_session", Context.MODE_PRIVATE)

    @Synchronized
    fun accessToken(): String? = baca()?.first

    @Synchronized
    fun refreshToken(): String? = baca()?.second

    @Synchronized
    fun simpan(auth: AuthDto) {
        simpanToken(auth.accessToken, auth.refreshToken)
    }

    @Synchronized
    fun perbaruiToken(accessToken: String, refreshToken: String?) {
        val refresh = refreshToken?.takeIf { it.isNotBlank() } ?: this.refreshToken().orEmpty()
        if (refresh.isBlank()) return
        simpanToken(accessToken, refresh)
    }

    @Synchronized
    fun hapus() {
        prefs.edit().clear().apply()
        legacyPrefs.edit().clear().apply()
    }

    private fun simpanToken(accessToken: String, refreshToken: String) {
        runCatching {
            val cipher = Cipher.getInstance(TRANSFORMASI)
            cipher.init(Cipher.ENCRYPT_MODE, kunci())
            val terenkripsi = cipher.doFinal("$accessToken\n$refreshToken".toByteArray(Charsets.UTF_8))
            val gabungan = cipher.iv + terenkripsi
            prefs.edit()
                .putString(KEY_PAYLOAD, Base64.encodeToString(gabungan, Base64.NO_WRAP))
                .apply()
            legacyPrefs.edit().clear().apply()
        }.onFailure {
            prefs.edit().clear().apply()
            legacyPrefs.edit().clear().apply()
        }
    }

    private fun baca(): Pair<String, String>? {
        val tersimpan = prefs.getString(KEY_PAYLOAD, null)
        if (tersimpan.isNullOrBlank()) return migrasiWarisan()

        return runCatching {
            val gabungan = Base64.decode(tersimpan, Base64.NO_WRAP)
            if (gabungan.size <= IV_BYTES) return@runCatching null
            val iv = gabungan.copyOfRange(0, IV_BYTES)
            val isi = gabungan.copyOfRange(IV_BYTES, gabungan.size)
            val cipher = Cipher.getInstance(TRANSFORMASI)
            cipher.init(Cipher.DECRYPT_MODE, kunci(), GCMParameterSpec(TAG_BITS, iv))
            val token = String(cipher.doFinal(isi), Charsets.UTF_8).split('\n', limit = 2)
            val access = token.getOrNull(0).orEmpty()
            val refresh = token.getOrNull(1).orEmpty()
            if (access.isBlank() || refresh.isBlank()) null else access to refresh
        }.getOrElse {
            prefs.edit().clear().apply()
            null
        }
    }

    
    private fun migrasiWarisan(): Pair<String, String>? {
        val access = legacyPrefs.getString(KEY_LEGACY_ACCESS, null)
        val refresh = legacyPrefs.getString(KEY_LEGACY_REFRESH, null)
        if (access.isNullOrBlank() || refresh.isNullOrBlank()) {
            legacyPrefs.edit().clear().apply()
            return null
        }
        simpanToken(access, refresh)
        return access to refresh
    }

    private fun kunci(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "izinmu.session.v1"
        const val TRANSFORMASI = "AES/GCM/NoPadding"
        const val KEY_PAYLOAD = "session_payload"
        const val KEY_LEGACY_ACCESS = "access_token"
        const val KEY_LEGACY_REFRESH = "refresh_token"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
    }
}
