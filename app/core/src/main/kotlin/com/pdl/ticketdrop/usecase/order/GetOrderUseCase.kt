package com.pdl.ticketdrop.usecase.order

import com.pdl.ticketdrop.usecase.order.request.GetOrderUseCaseReq
import com.pdl.ticketdrop.usecase.order.response.GetOrderUseCaseRes

interface GetOrderUseCase {
    fun execute(request: GetOrderUseCaseReq): GetOrderUseCaseRes
}
