package com.notfallrecorder

import java.security.MessageDigest
import java.security.SecureRandom

/** Simple salted SHA-256 Passwort-Prüfung (Prototyp-Niveau). */
object PasswordUtil {

    fun newSalt(): String {
        val b = ByteArray(16)
        SecureRandom().nextBytes(b)
        return b.toHex()
    }

    fun hash(password: String, saltHex: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(saltHex.toByteArray())
        return md.digest(password.toByteArray()).toHex()
    }

    private fun ByteArray.toHex(): String =
        joinToString("") { "%02x".format(it) }
}
