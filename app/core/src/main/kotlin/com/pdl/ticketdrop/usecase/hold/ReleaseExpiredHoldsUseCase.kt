package com.pdl.ticketdrop.usecase.hold

import com.pdl.ticketdrop.usecase.hold.response.ReleaseExpiredHoldsUseCaseRes

interface ReleaseExpiredHoldsUseCase {
    /** Expires every PENDING_PAYMENT order whose seat hold ran out and frees its seats. */
    fun execute(): ReleaseExpiredHoldsUseCaseRes
}
