package com.pdl.ticketdrop.fakedao.seat

import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.dto.seat.SeatHoldDto
import com.pdl.ticketdrop.enums.SeatStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Instant

class FakeEventSeatDaoTest {

    private val dao = FakeEventSeatDao(
        EventSeatDto(1, 10, "VIP", "A", 1, "VIP", SeatStatus.FREE),
        EventSeatDto(2, 10, "VIP", "A", 2, "VIP", SeatStatus.SOLD),
    )
    private val hold = SeatHoldDto(99, "alice", Instant.parse("2026-11-01T10:05:00Z"))

    @Test
    fun `holds a free seat once`() {
        assertThat(dao.tryHold(10, 1, hold)).isTrue()
        assertThat(dao.tryHold(10, 1, hold)).isFalse()
        assertThat(dao.statusOf(1)).isEqualTo(SeatStatus.HELD)
        assertThat(dao.holdOf(1)).isEqualTo(hold)
    }

    @Test
    fun `does not hold a sold seat or a seat of another event`() {
        assertThat(dao.tryHold(10, 2, hold)).isFalse()
        assertThat(dao.tryHold(11, 1, hold)).isFalse()
    }

    @Test
    fun `finds seats by ids within an event`() {
        assertThat(dao.findByIds(10, listOf(1, 2, 3)).map { it.id }).containsExactly(1L, 2L)
        assertThat(dao.findByIds(11, listOf(1))).isEmpty()
    }

    @Test
    fun `marks sold and releases only the seats held by the order`() {
        dao.tryHold(10, 1, hold)

        assertThat(dao.markSoldForOrder(99)).isEqualTo(1)
        assertThat(dao.statusOf(1)).isEqualTo(SeatStatus.SOLD)
        assertThat(dao.releaseForOrder(99)).isEqualTo(0)
        assertThat(dao.markSoldForOrder(12345)).isEqualTo(0)
    }
}
