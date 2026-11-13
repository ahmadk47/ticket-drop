package com.pdl.ticketdrop.usecase.admin

import com.pdl.ticketdrop.dao.IntegrationLogDao
import com.pdl.ticketdrop.dto.integration.IntegrationLogEntryDto
import com.pdl.ticketdrop.usecase.admin.request.ListIntegrationLogUseCaseReq
import com.pdl.ticketdrop.usecase.admin.response.ListIntegrationLogUseCaseRes

class ListIntegrationLogUseCaseImpl(private val integrationLogDao: IntegrationLogDao) : ListIntegrationLogUseCase {

    override fun execute(request: ListIntegrationLogUseCaseReq): ListIntegrationLogUseCaseRes {
        var limit: Int = request.limit
        if (limit < 1) {
            limit = 1
        }
        if (limit > MAX_LIMIT) {
            limit = MAX_LIMIT
        }
        val entries: List<IntegrationLogEntryDto> = integrationLogDao.findLatest(limit)
        return ListIntegrationLogUseCaseRes(entries)
    }

    companion object {
        const val MAX_LIMIT = 500
    }
}
