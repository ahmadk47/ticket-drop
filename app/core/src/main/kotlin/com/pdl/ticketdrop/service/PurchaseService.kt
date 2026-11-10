package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.payment.request.ConfirmPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.request.FailPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.ConfirmPurchaseUseCaseRes
import com.pdl.ticketdrop.usecase.payment.response.FailPurchaseUseCaseRes

interface PurchaseService {
    fun confirm(request: ConfirmPurchaseUseCaseReq): ConfirmPurchaseUseCaseRes
    fun fail(request: FailPurchaseUseCaseReq): FailPurchaseUseCaseRes
}
