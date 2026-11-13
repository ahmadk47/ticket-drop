package com.pdl.ticketdrop.launcher

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.context.annotation.Import
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import com.github.dockerjava.api.model.Ulimit
import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.wait.strategy.Wait
import org.testcontainers.utility.DockerImageName
import java.nio.file.Files
import java.time.Duration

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
        private val artemis = GenericContainer(DockerImageName.parse("apache/activemq-artemis:2.31.2"))
            .withEnv("ARTEMIS_USER", "artemis")
            .withEnv("ARTEMIS_PASSWORD", "artemis")
            .withExposedPorts(61616)
            .withCreateContainerCmdModifier { it.hostConfig!!.withUlimits(listOf(processLimitAboveHostUidUsage())) }
            .waitingFor(Wait.forLogMessage(".*Server is now live.*", 1).withStartupTimeout(Duration.ofMinutes(2)))
            .apply { start() }

        private fun processLimitAboveHostUidUsage() = Ulimit("nproc", 65535L, 65535L)

        @JvmStatic
        @DynamicPropertySource
        fun testProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.artemis.broker-url") { "tcp://${artemis.host}:${artemis.getMappedPort(61616)}?useTopologyForLoadBalancing=false" }
            registry.add("spring.artemis.user") { "artemis" }
            registry.add("spring.artemis.password") { "artemis" }
            registry.add("ticketdrop.tickets.outbound-dir") { TICKETS_DIR.toString() }
            registry.add("ticketdrop.venues.inbound-uri") { "file:$VENUES_DIR?move=.done&moveFailed=.error&delay=200" }
        }

        val TICKETS_DIR: java.nio.file.Path = Files.createTempDirectory("tickets")
        val VENUES_DIR: java.nio.file.Path = Files.createTempDirectory("venues")
    }

    protected fun json(body: Any? = null): HttpEntity<Any?> =
        HttpEntity(body, HttpHeaders().apply { contentType = MediaType.APPLICATION_JSON })
}
