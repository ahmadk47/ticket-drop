package com.pdl.ticketdrop.usecase.order

import com.pdl.ticketdrop.usecase.order.request.GetOrderUseCaseReq
import com.pdl.ticketdrop.usecase.order.response.GetOrderUseCaseRes

interface GetOrderUseCase {
    /** Throws NotFoundException when the order does not exist. */
    fun execute(request: GetOrderUseCaseReq): GetOrderUseCaseRes
}
