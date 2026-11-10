package com.pdl.ticketdrop.dao.hibernate.integration

import com.pdl.ticketdrop.dao.IntegrationLogDao
import com.pdl.ticketdrop.dao.hibernate.repository.IntegrationLogRepository
import com.pdl.ticketdrop.dto.integration.IntegrationLogDto
import com.pdl.ticketdrop.dto.integration.IntegrationLogEntryDto
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional

@Component
class IntegrationLogHibernateDao(
    private val integrationLogRepository: IntegrationLogRepository,
    private val integrationLogEntityMapper: IntegrationLogEntityMapper,
) : IntegrationLogDao {

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    override fun record(entry: IntegrationLogDto) {
        integrationLogRepository.save(integrationLogEntityMapper.toEntity(entry))
    }

    override fun findLatest(limit: Int): List<IntegrationLogEntryDto> =
        integrationLogRepository.findAllByOrderByIdDesc(PageRequest.of(0, limit)).map(integrationLogEntityMapper::toEntry)
}
