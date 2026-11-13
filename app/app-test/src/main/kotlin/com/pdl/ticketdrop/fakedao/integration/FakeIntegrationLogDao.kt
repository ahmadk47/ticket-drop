package com.pdl.ticketdrop.fakedao.integration

import com.pdl.ticketdrop.dao.IntegrationLogDao
import com.pdl.ticketdrop.dto.integration.IntegrationLogDto
import com.pdl.ticketdrop.dto.integration.IntegrationLogEntryDto
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList

class FakeIntegrationLogDao : IntegrationLogDao {
    val entries = CopyOnWriteArrayList<IntegrationLogDto>()

    override fun record(entry: IntegrationLogDto) {
        entries.add(entry)
    }

    override fun findLatest(limit: Int): List<IntegrationLogEntryDto> {
        val newestFirst = ArrayList<IntegrationLogEntryDto>()
        for (index in entries.indices.reversed()) {
            if (newestFirst.size == limit) {
                break
            }
            val e: IntegrationLogDto = entries[index]
            newestFirst.add(IntegrationLogEntryDto(index + 1L, Instant.EPOCH, e.channel, e.direction, e.payloadRef, e.status, e.error, e.attempts))
        }
        return newestFirst
    }
}
