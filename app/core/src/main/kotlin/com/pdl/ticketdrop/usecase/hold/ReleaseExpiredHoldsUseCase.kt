package com.pdl.ticketdrop.usecase.hold

import com.pdl.ticketdrop.usecase.hold.response.ReleaseExpiredHoldsUseCaseRes

interface ReleaseExpiredHoldsUseCase {
    fun execute(): ReleaseExpiredHoldsUseCaseRes
}
