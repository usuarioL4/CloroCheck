package com.clorocheck.app.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class Sesion(val token: String, val nombre: String, val email: String,
    val id: Long = 0, val rol: com.clorocheck.app.model.Rol = com.clorocheck.app.model.Rol.OPERADOR)

/** JWT cifrado con clave no exportable del Android Keystore; sin backup de SharedPreferences. */
class SesionStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("sesion_clorocheck", Context.MODE_PRIVATE)
    private val alias = "clorocheck_sesion_aes"

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existente = store.getKey(alias, null) as? SecretKey
        if (existente != null) return existente
        val generador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generador.init(
            KeyGenParameterSpec.Builder(
                alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generador.generateKey()
    }

    private fun cifrar(texto: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val bytes = cipher.iv + cipher.doFinal(texto.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun descifrar(valor: String): String {
        val bytes = Base64.decode(valor, Base64.NO_WRAP)
        require(bytes.size > 12)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        return String(cipher.doFinal(bytes.copyOfRange(12, bytes.size)), Charsets.UTF_8)
    }

    fun leer(): Sesion? {
        // Una instalación antigua podría tener token en texto plano: no reutilizarlo.
        if (prefs.contains("token")) {
            prefs.edit().clear().apply()
            return null
        }
        val cifrado = prefs.getString("token_cifrado", null) ?: return null
        if (!prefs.contains("id") || !prefs.contains("rol")) { limpiar(); return null }
        return try {
            Sesion(
                token = descifrar(cifrado),
                nombre = prefs.getString("nombre", "").orEmpty(),
                email = prefs.getString("email", "").orEmpty(),
                id = prefs.getLong("id", 0),
                rol = com.clorocheck.app.model.Rol.valueOf(prefs.getString("rol", "CONSULTOR")!!)
            )
        } catch (e: Exception) {
            prefs.edit().clear().apply()
            null
        }
    }

    fun guardar(sesion: Sesion) {
        prefs.edit()
            .putString("token_cifrado", cifrar(sesion.token))
            .putString("nombre", sesion.nombre)
            .putString("email", sesion.email)
            .putLong("id", sesion.id)
            .putString("rol", sesion.rol.name)
            .remove("token")
            .apply()
    }

    fun limpiar() { prefs.edit().clear().apply() }
}
