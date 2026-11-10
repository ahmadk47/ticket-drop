package com.pdl.ticketdrop.dto.integration

import com.pdl.ticketdrop.enums.IntegrationStatus

data class IntegrationLogDto(
    val channel: String,
    val direction: String,
    val payloadRef: String?,
    val status: IntegrationStatus,
    val error: String?,
    val attempts: Int,
)
