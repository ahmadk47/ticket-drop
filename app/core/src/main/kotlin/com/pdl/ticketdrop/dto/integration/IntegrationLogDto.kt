package com.pdl.ticketdrop.dto.integration

import com.pdl.ticketdrop.enums.IntegrationDirection
import com.pdl.ticketdrop.enums.IntegrationStatus

data class IntegrationLogDto(
    val channel: String,
    val direction: IntegrationDirection,
    val payloadRef: String?,
    val status: IntegrationStatus,
    val error: String?,
    val attempts: Int,
)
