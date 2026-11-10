package com.pdl.ticketdrop.launcher

import com.pdl.ticketdrop.testsupport.TestKeyStores
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.context.annotation.Import
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.nio.file.Files

/** Shared Spring context: Postgres container, dev seed (incl. users), throw-away JWT keystore. */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = [
        "spring.liquibase.enabled=true",
        "spring.liquibase.change-log=classpath:db/changelog/db.changelog-master.yaml",
        "spring.liquibase.contexts=dev",
    ],
)
@Import(PostgresTestConfig::class)
abstract class LauncherIntegrationTest {

    @Autowired
    protected lateinit var rest: TestRestTemplate

    companion object {
        @JvmStatic
        @DynamicPropertySource
        fun jwtKeystore(registry: DynamicPropertyRegistry) {
            val path = TestKeyStores.createJwtKeyStore(Files.createTempDirectory("launcher-test"))
            registry.add("ticketdrop.jwt.keystore-path") { path.toString() }
            registry.add("ticketdrop.jwt.keystore-password") { TestKeyStores.STORE_PASSWORD }
            registry.add("ticketdrop.jwt.key-password") { TestKeyStores.KEY_PASSWORD }
        }

        const val CUSTOMER_PASSWORD = "customer-pass"
        const val ADMIN_PASSWORD = "admin-pass"
    }

    protected fun login(username: String, password: String): String {
        val res = rest.postForEntity("/auth/login", mapOf("username" to username, "password" to password), Map::class.java)
        check(res.statusCode == HttpStatus.OK) { "login failed for $username: ${res.statusCode}" }
        return res.body!!["accessToken"] as String
    }

    protected fun withToken(token: String, body: Any? = null): HttpEntity<Any?> =
        HttpEntity(body, HttpHeaders().apply {
            setBearerAuth(token)
            contentType = MediaType.APPLICATION_JSON
        })
}
