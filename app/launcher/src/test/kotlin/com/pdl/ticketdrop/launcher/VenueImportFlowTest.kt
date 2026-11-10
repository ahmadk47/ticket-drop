package com.pdl.ticketdrop.launcher

import org.assertj.core.api.Assertions.assertThat
import org.awaitility.Awaitility.await
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import java.nio.file.Files
import java.time.Duration

/** The SFTP endpoint is swapped for a local folder here; the real SFTP server is exercised in the local run. */
class VenueImportFlowTest(@Autowired private val jdbc: JdbcTemplate) : LauncherIntegrationTest() {

    @Test
    fun `a seating map file creates the venue with its seats`() {
        Files.writeString(VENUES_DIR.resolve("riverside.csv"), "venue,city,section,priceTier,rows,seatsPerRow\nRiverside Hall,Aqaba,Stalls,STANDARD,3,5\n")

        await().atMost(Duration.ofSeconds(15)).ignoreExceptions().untilAsserted {
            val seats = jdbc.queryForObject(
                "select count(*) from TD_SEAT s join TD_VENUE_SECTION vs on vs.id = s.section_id join TD_VENUE v on v.id = vs.venue_id where v.name = 'Riverside Hall'",
                Int::class.java,
            )
            assertThat(seats).isEqualTo(15)
        }
    }
}
