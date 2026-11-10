package com.pdl.ticketdrop.dao.hibernate.user

import com.pdl.ticketdrop.dao.UserDao
import com.pdl.ticketdrop.dao.hibernate.repository.AppUserRepository
import com.pdl.ticketdrop.dto.user.UserDto
import org.springframework.stereotype.Component

@Component
class UserHibernateDao(
    private val appUserRepository: AppUserRepository,
    private val userEntityMapper: UserEntityMapper,
) : UserDao {

    override fun findByUsername(username: String): UserDto? =
        appUserRepository.findByUsername(username)?.let(userEntityMapper::toDto)
}
