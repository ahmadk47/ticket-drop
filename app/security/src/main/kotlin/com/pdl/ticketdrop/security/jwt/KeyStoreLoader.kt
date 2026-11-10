package com.pdl.ticketdrop.security.jwt

import java.io.FileInputStream
import java.security.KeyPair
import java.security.KeyStore
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey

object KeyStoreLoader {

    fun loadRsaKeyPair(path: String, storePassword: String, alias: String, keyPassword: String): KeyPair {
        val keyStore = KeyStore.getInstance("JKS")
        FileInputStream(path).use { keyStore.load(it, storePassword.toCharArray()) }

        val privateKey = keyStore.getKey(alias, keyPassword.toCharArray()) as? RSAPrivateKey
            ?: throw IllegalStateException("No RSA private key with alias '$alias' in $path")
        val publicKey = keyStore.getCertificate(alias).publicKey as RSAPublicKey
        return KeyPair(publicKey, privateKey)
    }
}
