package com.pdl.ticketdrop.controller.admin

import com.pdl.ticketdrop.controller.admin.response.EventStatsResponse
import com.pdl.ticketdrop.controller.admin.response.IntegrationLogResponse
import com.pdl.ticketdrop.formatter.admin.AdminResponseFormatter
import com.pdl.ticketdrop.service.AdminService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/admin")
class AdminController(
    private val adminService: AdminService,
    private val adminResponseFormatter: AdminResponseFormatter,
) {

    @GetMapping("/events/{eventId}/stats")
    fun eventStats(@PathVariable eventId: Long): EventStatsResponse {
        return adminResponseFormatter.format(adminService.eventStats(eventId))
    }

    @GetMapping("/integration-log")
    fun integrationLog(@RequestParam(defaultValue = "100") limit: Int): List<IntegrationLogResponse> {
        return adminService.integrationLog(limit).map(adminResponseFormatter::format)
    }
}
