package com.pdl.ticketdrop.usecase.admin

import com.pdl.ticketdrop.dto.event.EventDto
import com.pdl.ticketdrop.dto.integration.IntegrationLogDto
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.enums.EventStatus
import com.pdl.ticketdrop.enums.IntegrationDirection
import com.pdl.ticketdrop.enums.IntegrationStatus
import com.pdl.ticketdrop.enums.SeatStatus
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.fakedao.event.FakeEventDao
import com.pdl.ticketdrop.fakedao.integration.FakeIntegrationLogDao
import com.pdl.ticketdrop.fakedao.seat.FakeEventSeatDao
import com.pdl.ticketdrop.fakeport.admin.FakeAttendanceExportPort
import com.pdl.ticketdrop.usecase.admin.request.ExportAttendanceUseCaseReq
import com.pdl.ticketdrop.usecase.admin.request.GetEventStatsUseCaseReq
import com.pdl.ticketdrop.usecase.admin.request.ListIntegrationLogUseCaseReq
import com.pdl.ticketdrop.usecase.event.GetEventUseCaseImpl
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class AdminUseCasesTest {

    private val getEvent = GetEventUseCaseImpl(FakeEventDao(EventDto(1, 1, "Launch Night", Instant.EPOCH, Instant.EPOCH, EventStatus.ON_SALE)))
    private val seatDao = FakeEventSeatDao(
        EventSeatDto(1, 1, "VIP", "A", 1, "VIP", SeatStatus.FREE),
        EventSeatDto(2, 1, "VIP", "A", 2, "VIP", SeatStatus.SOLD),
        EventSeatDto(3, 1, "VIP", "A", 3, "VIP", SeatStatus.SOLD),
    )

    @Test
    fun `counts seats by status`() {
        val stats = GetEventStatsUseCaseImpl(getEvent, seatDao).execute(GetEventStatsUseCaseReq(1)).stats

        assertThat(listOf(stats.free, stats.held, stats.sold, stats.total)).containsExactly(1L, 0L, 2L, 3L)
        assertThatThrownBy { GetEventStatsUseCaseImpl(getEvent, seatDao).execute(GetEventStatsUseCaseReq(9)) }
            .isInstanceOf(NotFoundException::class.java)
    }

    @Test
    fun `exports only sold seats`() {
        val port = FakeAttendanceExportPort()

        val res = ExportAttendanceUseCaseImpl(getEvent, seatDao, port).execute(ExportAttendanceUseCaseReq(1))

        assertThat(res.exportedLines).isEqualTo(2)
        assertThat(port.exports.getValue(1).map { it.seatNumber }).containsExactly(2, 3)
    }

    @Test
    fun `lists the newest log entries first, capped`() {
        val log = FakeIntegrationLogDao().apply {
            record(IntegrationLogDto("a", IntegrationDirection.IN, "1", IntegrationStatus.SUCCESS, null, 1))
            record(IntegrationLogDto("b", IntegrationDirection.IN, "2", IntegrationStatus.SUCCESS, null, 1))
        }

        val entries = ListIntegrationLogUseCaseImpl(log).execute(ListIntegrationLogUseCaseReq(1)).entries

        assertThat(entries.map { it.channel }).containsExactly("b")
    }
}
