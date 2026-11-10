package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.dto.integration.IntegrationLogDto
import com.pdl.ticketdrop.dto.integration.IntegrationLogEntryDto

interface IntegrationLogDao {
    fun record(entry: IntegrationLogDto)

    /** Newest first. */
    fun findLatest(limit: Int): List<IntegrationLogEntryDto>
}
