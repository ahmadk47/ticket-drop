package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.hold.ReleaseExpiredHoldsUseCase
import com.pdl.ticketdrop.usecase.hold.response.ReleaseExpiredHoldsUseCaseRes
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class HoldServiceImpl(private val releaseExpiredHoldsUseCase: ReleaseExpiredHoldsUseCase) : HoldService {

    @Transactional
    override fun releaseExpiredHolds(): ReleaseExpiredHoldsUseCaseRes {
        return releaseExpiredHoldsUseCase.execute()
    }
}
