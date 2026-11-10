package com.pdl.ticketdrop.launcher

import org.assertj.core.api.Assertions.assertThat
import org.awaitility.Awaitility.await
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import java.nio.file.Files
import java.time.Duration

class PromoImportFlowTest(@Autowired private val jdbc: JdbcTemplate) : LauncherIntegrationTest() {

    @Test
    fun `imports good promo lines and dead-letters the bad one`() {
        Files.writeString(PROMO_DIR.resolve("launch.csv"), "eventId,code,discountPct,maxUses\n1,LAUNCH-15,15,200\n1,BROKEN,lots,1\n")

        await().atMost(Duration.ofSeconds(15)).ignoreExceptions().untilAsserted {
            assertThat(jdbc.queryForObject("select discount_pct from TD_PROMO_CODE where code = 'LAUNCH-15'", Int::class.java)).isEqualTo(15)
            val dead = jdbc.queryForObject(
                "select status from TD_INTEGRATION_LOG where channel = 'file:promo-codes' and payload_ref = 'launch.csv:3'",
                String::class.java,
            )
            assertThat(dead).isEqualTo("DEAD_LETTERED")
        }
    }
}
