package com.pdl.ticketdrop.dto.integration

import com.pdl.ticketdrop.enums.IntegrationDirection
import com.pdl.ticketdrop.enums.IntegrationStatus
import java.time.Instant

data class IntegrationLogEntryDto(
    val id: Long,
    val createdAt: Instant,
    val channel: String,
    val direction: IntegrationDirection,
    val payloadRef: String?,
    val status: IntegrationStatus,
    val error: String?,
    val attempts: Int,
)
