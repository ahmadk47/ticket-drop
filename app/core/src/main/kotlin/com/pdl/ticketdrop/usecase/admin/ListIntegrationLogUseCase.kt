package com.pdl.ticketdrop.usecase.admin

import com.pdl.ticketdrop.usecase.admin.request.ListIntegrationLogUseCaseReq
import com.pdl.ticketdrop.usecase.admin.response.ListIntegrationLogUseCaseRes

interface ListIntegrationLogUseCase {
    fun execute(request: ListIntegrationLogUseCaseReq): ListIntegrationLogUseCaseRes
}
