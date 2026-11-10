package com.pdl.ticketdrop.fakedao.integration

import com.pdl.ticketdrop.dao.IntegrationLogDao
import com.pdl.ticketdrop.dto.integration.IntegrationLogDto
import java.util.concurrent.CopyOnWriteArrayList

class FakeIntegrationLogDao : IntegrationLogDao {
    val entries = CopyOnWriteArrayList<IntegrationLogDto>()

    override fun record(entry: IntegrationLogDto) {
        entries += entry
    }
}
