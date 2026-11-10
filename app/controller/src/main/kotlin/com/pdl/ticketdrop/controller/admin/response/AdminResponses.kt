package com.pdl.ticketdrop.controller.admin.response

import java.time.Instant

data class EventStatsResponse(val eventId: Long, val free: Long, val held: Long, val sold: Long, val total: Long)

data class IntegrationLogResponse(
    val id: Long,
    val createdAt: Instant,
    val channel: String,
    val direction: String,
    val payloadRef: String?,
    val status: String,
    val error: String?,
    val attempts: Int,
)

data class AttendanceExportResponse(val eventId: Long, val exportedLines: Int)
