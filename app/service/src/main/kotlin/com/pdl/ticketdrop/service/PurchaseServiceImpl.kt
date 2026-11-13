package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.payment.ConfirmPurchaseUseCase
import com.pdl.ticketdrop.usecase.payment.FailPurchaseUseCase
import com.pdl.ticketdrop.usecase.payment.request.ConfirmPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.request.FailPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.ConfirmPurchaseUseCaseRes
import com.pdl.ticketdrop.usecase.payment.response.FailPurchaseUseCaseRes
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class PurchaseServiceImpl(
    private val confirmPurchaseUseCase: ConfirmPurchaseUseCase,
    private val failPurchaseUseCase: FailPurchaseUseCase,
) : PurchaseService {

    @Transactional
    override fun confirm(request: ConfirmPurchaseUseCaseReq): ConfirmPurchaseUseCaseRes {
        return confirmPurchaseUseCase.execute(request)
    }

    @Transactional
    override fun fail(request: FailPurchaseUseCaseReq): FailPurchaseUseCaseRes {
        return failPurchaseUseCase.execute(request)
    }
}
