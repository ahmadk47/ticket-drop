package com.pdl.ticketdrop.integration.file

import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.integration.common.message.PromoCodeLineMessage
import com.pdl.ticketdrop.integration.dispatcher.DispatchOutcome
import com.pdl.ticketdrop.integration.dispatcher.MessageDispatcher
import com.pdl.ticketdrop.service.PromoCodeService
import com.pdl.ticketdrop.usecase.promo.request.UpsertPromoCodeUseCaseReq
import com.pdl.ticketdrop.usecase.promo.response.UpsertPromoCodeUseCaseRes
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.apache.camel.impl.DefaultCamelContext
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.awaitility.Awaitility.await
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CompletableFuture

class PromoCodeImportTest {

    @TempDir
    lateinit var dir: Path

    @Test
    fun `dispatches every data line of a csv file and moves it to done`() {
        val dispatcher = mockk<MessageDispatcher> { every { dispatch(any()) } returns CompletableFuture.completedFuture(DispatchOutcome.HANDLED) }
        Files.writeString(dir.resolve("codes.csv"), "eventId,code,discountPct,maxUses\n1,EARLY-10,10,100\n\n1,VIP-20,20,5\n")

        DefaultCamelContext().use { context ->
            context.addRoutes(PromoCodeImportRoute(dispatcher, dir.toString()))
            context.start()
            await().untilAsserted {
                verify { dispatcher.dispatch(PromoCodeLineMessage("codes.csv", 2, "1,EARLY-10,10,100")) }
                verify { dispatcher.dispatch(PromoCodeLineMessage("codes.csv", 4, "1,VIP-20,20,5")) }
                assertThat(dir.resolve(".done/codes.csv")).exists()
            }
        }
        verify(exactly = 2) { dispatcher.dispatch(any()) }
    }

    @Test
    fun `handler parses a line and rejects malformed ones`() {
        val service = mockk<PromoCodeService> { every { upsert(any()) } returns UpsertPromoCodeUseCaseRes("EARLY-10", true) }
        val handler = PromoCodeLineHandler(service)

        handler.handle(PromoCodeLineMessage("codes.csv", 2, "1, early-10 ,10,100"))
        verify { service.upsert(UpsertPromoCodeUseCaseReq(1, "EARLY-10", 10, 100)) }

        assertThatThrownBy { handler.handle(PromoCodeLineMessage("codes.csv", 3, "1,BAD")) }.isInstanceOf(ValidationException::class.java)
        assertThatThrownBy { handler.handle(PromoCodeLineMessage("codes.csv", 4, "1,BAD,ten,5")) }
            .isInstanceOf(ValidationException::class.java).hasMessageContaining("discountPct")
    }
}
