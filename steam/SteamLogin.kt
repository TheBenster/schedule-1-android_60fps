package com.schedule1.recomp

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties.*
import java.io.File
import java.security.KeyStore
import javax.crypto.*
import javax.crypto.spec.GCMParameterSpec

internal class SteamLogin(context: Context) {
    private val file = File(context.noBackupFilesDir, "steam.session")
    private val alias = "launcher.steam"
    private val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    fun clear() {
        keys.deleteEntry(alias)
        check(!file.exists() || file.delete())
    }

    private fun read(): SteamSession.SignedIn {
        val data = file.readBytes()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, keys.getKey(alias, null), GCMParameterSpec(128, data, 0, 12))
        val fields = cipher.doFinal(data, 12, data.size - 12).decodeToString().split('\u0000', limit = 2)
        return SteamSession.SignedIn(fields.first(), fields[1])
    }

    fun authenticate(session: SteamSession, qr: (String) -> Unit) {
        check(session.connect())
        val cached = if (file.exists()) runCatching { read() }.getOrNull() else null
        val auth = cached ?: checkNotNull(session.signInWithQr("Android launcher", qr))
        if (session.logOn(auth.account, auth.refreshToken) != "OK") {
            clear()
            error("Steam logon failed")
        }
        if (cached == null) {
            val key = KeyGenerator.getInstance(KEY_ALGORITHM_AES, "AndroidKeyStore").run {
                init(KeyGenParameterSpec.Builder(alias, PURPOSE_ENCRYPT or PURPOSE_DECRYPT)
                    .setBlockModes(BLOCK_MODE_GCM).setEncryptionPaddings(ENCRYPTION_PADDING_NONE).build())
                generateKey()
            }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            file.writeBytes(cipher.iv + cipher.doFinal((auth.account + "\u0000" + auth.refreshToken).encodeToByteArray()))
        }
    }
}
