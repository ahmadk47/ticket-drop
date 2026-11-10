package com.pdl.ticketdrop.fakedao.order

import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.enums.OrderStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant

class FakeOrderDaoTest {

    @Test
    fun `updates status only from the expected state`() {
        val dao = FakeOrderDao()
        val id = dao.create(NewOrderDto(1, "alice", PriceDto(BigDecimal.ONE, "JOD"), emptyList()), Instant.EPOCH)

        assertThat(dao.updateStatus(id, OrderStatus.PENDING_PAYMENT, OrderStatus.PAID, "pay-1", Instant.EPOCH)).isTrue()
        assertThat(dao.updateStatus(id, OrderStatus.PENDING_PAYMENT, OrderStatus.FAILED, null, Instant.EPOCH)).isFalse()
        assertThat(dao.findById(id)!!.status).isEqualTo(OrderStatus.PAID)
    }
}
