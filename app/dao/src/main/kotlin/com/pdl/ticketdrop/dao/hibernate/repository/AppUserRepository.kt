package com.pdl.ticketdrop.dao.hibernate.repository

import com.pdl.ticketdrop.entities.AppUserEntity
import org.springframework.data.jpa.repository.JpaRepository

interface AppUserRepository : JpaRepository<AppUserEntity, Long> {
    fun findByUsername(username: String): AppUserEntity?
}
