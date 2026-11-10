package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.hold.response.ReleaseExpiredHoldsUseCaseRes

interface HoldService {
    fun releaseExpiredHolds(): ReleaseExpiredHoldsUseCaseRes
}
