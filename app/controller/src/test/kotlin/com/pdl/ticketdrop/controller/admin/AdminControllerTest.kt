package com.pdl.ticketdrop.controller.admin

import com.pdl.ticketdrop.controller.standaloneMockMvc
import com.pdl.ticketdrop.dto.admin.EventStatsDto
import com.pdl.ticketdrop.dto.integration.IntegrationLogEntryDto
import com.pdl.ticketdrop.enums.IntegrationDirection
import com.pdl.ticketdrop.enums.IntegrationStatus
import com.pdl.ticketdrop.formatter.admin.AdminResponseFormatter
import com.pdl.ticketdrop.service.AdminService
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

class AdminControllerTest {

    private val adminService = mockk<AdminService>()
    private val mockMvc = standaloneMockMvc(AdminController(adminService, AdminResponseFormatter()))

    @Test
    fun `returns stats, the integration log and starts an attendance export`() {
        every { adminService.eventStats(1) } returns EventStatsDto(1, 390, 6, 4)
        every { adminService.integrationLog(100) } returns listOf(
            IntegrationLogEntryDto(9, Instant.parse("2026-11-10T10:00:00Z"), "http:payment-provider", IntegrationDirection.OUT, "order:7", IntegrationStatus.FAILED, "down", 4),
        )
        every { adminService.exportAttendance(1) } returns 4

        mockMvc.get("/admin/events/1/stats").andExpect {
            status { isOk() }
            jsonPath("\$.sold") { value(4) }
            jsonPath("\$.total") { value(400) }
        }
        mockMvc.get("/admin/integration-log").andExpect {
            status { isOk() }
            jsonPath("\$[0].attempts") { value(4) }
            jsonPath("\$[0].status") { value("FAILED") }
        }
        mockMvc.post("/admin/events/1/attendance-export").andExpect {
            status { isAccepted() }
            jsonPath("\$.exportedLines") { value(4) }
        }
    }
}
