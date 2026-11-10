package com.pdl.ticketdrop.usecase.admin

import com.pdl.ticketdrop.dao.IntegrationLogDao
import com.pdl.ticketdrop.usecase.admin.request.ListIntegrationLogUseCaseReq
import com.pdl.ticketdrop.usecase.admin.response.ListIntegrationLogUseCaseRes

class ListIntegrationLogUseCaseImpl(private val integrationLogDao: IntegrationLogDao) : ListIntegrationLogUseCase {

    override fun execute(request: ListIntegrationLogUseCaseReq) =
        ListIntegrationLogUseCaseRes(integrationLogDao.findLatest(request.limit.coerceIn(1, MAX_LIMIT)))

    companion object {
        const val MAX_LIMIT = 500
    }
}
