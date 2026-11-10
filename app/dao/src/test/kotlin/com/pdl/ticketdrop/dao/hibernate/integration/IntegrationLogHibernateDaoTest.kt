package com.pdl.ticketdrop.dao.hibernate.integration

import com.pdl.ticketdrop.dao.hibernate.HibernateDaoTest
import com.pdl.ticketdrop.dto.integration.IntegrationLogDto
import com.pdl.ticketdrop.enums.IntegrationDirection
import com.pdl.ticketdrop.enums.IntegrationStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

class IntegrationLogHibernateDaoTest(
    @Autowired private val integrationLogDao: IntegrationLogHibernateDao,
    @Autowired private val jdbc: JdbcTemplate,
) : HibernateDaoTest() {

    @Test
    fun `records an entry with its attempts`() {
        integrationLogDao.record(
            IntegrationLogDto("http:payment-provider", IntegrationDirection.OUT, "order:7", IntegrationStatus.FAILED, "connection refused", 4),
        )

        val row = jdbc.queryForMap("select channel, status, attempts, created_at from TD_INTEGRATION_LOG where payload_ref = 'order:7'")
        assertThat(row["channel"]).isEqualTo("http:payment-provider")
        assertThat(row["status"]).isEqualTo("FAILED")
        assertThat(row["attempts"]).isEqualTo(4)
        assertThat(row["created_at"]).isNotNull()
    }
}
