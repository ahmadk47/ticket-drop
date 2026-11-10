package com.pdl.ticketdrop.security.jwt

import com.pdl.ticketdrop.testsupport.TestKeyStores
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey

class KeyStoreLoaderTest {

    @TempDir
    lateinit var dir: Path

    @Test
    fun `loads the rsa key pair from a jks keystore`() {
        val path = TestKeyStores.createJwtKeyStore(dir)

        val keyPair = KeyStoreLoader.loadRsaKeyPair(
            path.toString(), TestKeyStores.STORE_PASSWORD, TestKeyStores.ALIAS, TestKeyStores.KEY_PASSWORD,
        )

        assertThat(keyPair.public).isInstanceOf(RSAPublicKey::class.java)
        assertThat(keyPair.private).isInstanceOf(RSAPrivateKey::class.java)
    }

    @Test
    fun `fails clearly for an unknown alias`() {
        val path = TestKeyStores.createJwtKeyStore(dir)

        assertThatThrownBy {
            KeyStoreLoader.loadRsaKeyPair(path.toString(), TestKeyStores.STORE_PASSWORD, "missing", TestKeyStores.KEY_PASSWORD)
        }.isInstanceOf(IllegalStateException::class.java).hasMessageContaining("missing")
    }
}
