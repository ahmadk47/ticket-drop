package com.pdl.ticketdrop.testsupport

import java.nio.file.Path

/** Creates throw-away JKS keystores for tests with the JDK's keytool. Never used outside tests. */
object TestKeyStores {
    const val ALIAS = "jwt"
    const val STORE_PASSWORD = "test-store-pass"
    const val KEY_PASSWORD = "test-key-pass"

    fun createJwtKeyStore(dir: Path): Path {
        val path = dir.resolve("jwt-test.jks")
        val keytool = Path.of(System.getProperty("java.home"), "bin", "keytool").toString()
        val process = ProcessBuilder(
            keytool, "-genkeypair", "-alias", ALIAS, "-keyalg", "RSA", "-keysize", "2048", "-validity", "1",
            "-dname", "CN=ticket-drop-test", "-storetype", "JKS", "-keystore", path.toString(),
            "-storepass", STORE_PASSWORD, "-keypass", KEY_PASSWORD,
        ).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        check(process.waitFor() == 0) { "keytool failed: $output" }
        return path
    }
}
