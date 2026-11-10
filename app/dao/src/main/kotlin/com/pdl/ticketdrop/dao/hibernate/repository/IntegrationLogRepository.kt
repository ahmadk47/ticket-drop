package com.pdl.ticketdrop.dao.hibernate.repository

import com.pdl.ticketdrop.entities.TD_IntegrationLog
import org.springframework.data.jpa.repository.JpaRepository

interface IntegrationLogRepository : JpaRepository<TD_IntegrationLog, Long>
