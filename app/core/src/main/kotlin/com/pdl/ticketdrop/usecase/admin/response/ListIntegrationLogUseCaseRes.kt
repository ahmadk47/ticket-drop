package com.pdl.ticketdrop.usecase.admin.response

import com.pdl.ticketdrop.dto.integration.IntegrationLogEntryDto

data class ListIntegrationLogUseCaseRes(val entries: List<IntegrationLogEntryDto>)
