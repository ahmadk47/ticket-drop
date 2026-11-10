package com.pdl.ticketdrop.dao.hibernate.integration

import com.pdl.ticketdrop.dto.integration.IntegrationLogDto
import com.pdl.ticketdrop.dto.integration.IntegrationLogEntryDto
import com.pdl.ticketdrop.enums.IntegrationStatus
import com.pdl.ticketdrop.entities.TD_IntegrationLog
import org.springframework.stereotype.Component

@Component
class IntegrationLogEntityMapper {

    fun toEntity(entry: IntegrationLogDto) = TD_IntegrationLog(
        channel = entry.channel,
        direction = entry.direction,
        payloadRef = entry.payloadRef,
        status = entry.status.name,
        error = entry.error?.take(2000),
        attempts = entry.attempts,
    )

    fun toEntry(entity: TD_IntegrationLog) = IntegrationLogEntryDto(
        id = entity.id!!,
        createdAt = entity.createdAt!!,
        channel = entity.channel,
        direction = entity.direction,
        payloadRef = entity.payloadRef,
        status = IntegrationStatus.valueOf(entity.status),
        error = entity.error,
        attempts = entity.attempts,
    )
}
