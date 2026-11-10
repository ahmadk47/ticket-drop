package com.pdl.ticketdrop.usecase.order

import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.fakedao.order.FakeOrderDao
import com.pdl.ticketdrop.usecase.order.request.GetOrderUseCaseReq
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant

class GetOrderUseCaseImplTest {

    private val orderDao = FakeOrderDao()
    private val useCase = GetOrderUseCaseImpl(orderDao)
    private val orderId = orderDao.create(NewOrderDto(1, "alice", PriceDto(BigDecimal.TEN, "JOD"), emptyList()), Instant.EPOCH)

    @Test
    fun `owner reads the order`() {
        assertThat(useCase.execute(GetOrderUseCaseReq(orderId, "alice")).order.customerRef).isEqualTo("alice")
    }

    @Test
    fun `another customer gets not found`() {
        assertThatThrownBy { useCase.execute(GetOrderUseCaseReq(orderId, "bob")) }
            .isInstanceOf(NotFoundException::class.java)
            .hasMessage("Order $orderId not found")
    }
}
