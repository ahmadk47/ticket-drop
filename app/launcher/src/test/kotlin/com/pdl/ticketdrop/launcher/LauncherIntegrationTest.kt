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
import com.github.dockerjava.api.model.Ulimit
import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.wait.strategy.Wait
import org.testcontainers.utility.DockerImageName
import java.nio.file.Files
import java.time.Duration

/** Shared Spring context: Postgres and Artemis containers, dev seed (incl. users), throw-away JWT keystore. */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = [
        "spring.liquibase.enabled=true",
        "spring.liquibase.change-log=classpath:db/changelog/db.changelog-master.yaml",
        "spring.liquibase.contexts=dev",
        "ticketdrop.payment.provider-url=http://localhost:1/payments",
        "ticketdrop.integration.retry.redelivery-delay=10ms",
        "ticketdrop.integration.retry.maximum-redelivery-delay=50ms",
        "ticketdrop.holds.expiry-check-period=200",
        "ticketdrop.holds.expiry-check-delay=0",
    ],
)
@Import(PostgresTestConfig::class)
abstract class LauncherIntegrationTest {

    @Autowired
    protected lateinit var rest: TestRestTemplate

    companion object {
        /** Real Artemis broker in Docker (same image as docker-compose), started once for all launcher tests. */
        private val artemis = GenericContainer(DockerImageName.parse("apache/activemq-artemis:2.31.2"))
            .withEnv("ARTEMIS_USER", "artemis")
            .withEnv("ARTEMIS_PASSWORD", "artemis")
            .withExposedPorts(61616)
            // The image runs as uid 1001; Linux counts processes per uid across the host, so the
            // default nproc limit (4096) is easily reached on a busy dev machine. Raise it.
            .withCreateContainerCmdModifier { it.hostConfig!!.withUlimits(listOf(Ulimit("nproc", 65535L, 65535L))) }
            .waitingFor(Wait.forLogMessage(".*Server is now live.*", 1).withStartupTimeout(Duration.ofMinutes(2)))
            .apply { start() }

        @JvmStatic
        @DynamicPropertySource
        fun testProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.artemis.broker-url") { "tcp://${artemis.host}:${artemis.getMappedPort(61616)}?useTopologyForLoadBalancing=false" }
            registry.add("spring.artemis.user") { "artemis" }
            registry.add("spring.artemis.password") { "artemis" }
            val path = TestKeyStores.createJwtKeyStore(Files.createTempDirectory("launcher-test"))
            registry.add("ticketdrop.jwt.keystore-path") { path.toString() }
            registry.add("ticketdrop.jwt.keystore-password") { TestKeyStores.STORE_PASSWORD }
            registry.add("ticketdrop.jwt.key-password") { TestKeyStores.KEY_PASSWORD }
            registry.add("ticketdrop.tickets.outbound-dir") { TICKETS_DIR.toString() }
            registry.add("ticketdrop.promo.inbound-dir") { PROMO_DIR.toString() }
            registry.add("ticketdrop.venues.outbound-uri") { "file:$ATTENDANCE_DIR" }
            registry.add("ticketdrop.venues.inbound-uri") { "file:$VENUES_DIR?move=.done&moveFailed=.error&delay=200" }
        }

        val TICKETS_DIR: java.nio.file.Path = Files.createTempDirectory("tickets")
        val PROMO_DIR: java.nio.file.Path = Files.createTempDirectory("promo")
        val VENUES_DIR: java.nio.file.Path = Files.createTempDirectory("venues")
        val ATTENDANCE_DIR: java.nio.file.Path = Files.createTempDirectory("attendance")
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
