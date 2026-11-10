package com.pdl.ticketdrop.dao.hibernate.integration

import com.pdl.ticketdrop.dto.integration.IntegrationLogDto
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
}
