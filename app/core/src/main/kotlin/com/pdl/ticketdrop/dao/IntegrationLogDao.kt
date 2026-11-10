package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.dto.integration.IntegrationLogDto

interface IntegrationLogDao {
    fun record(entry: IntegrationLogDto)
}
