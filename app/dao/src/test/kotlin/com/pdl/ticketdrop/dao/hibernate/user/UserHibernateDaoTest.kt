package com.pdl.ticketdrop.dao.hibernate.user

import com.pdl.ticketdrop.dao.hibernate.HibernateDaoTest
import com.pdl.ticketdrop.enums.UserRole
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired

class UserHibernateDaoTest(@Autowired private val userDao: UserHibernateDao) : HibernateDaoTest() {

    @Test
    fun `finds seeded users by username`() {
        val admin = userDao.findByUsername("admin")!!
        assertThat(admin.role).isEqualTo(UserRole.ADMIN)
        assertThat(admin.passwordHash).startsWith("\$2a\$10\$")

        assertThat(userDao.findByUsername("customer1")!!.role).isEqualTo(UserRole.CUSTOMER)
        assertThat(userDao.findByUsername("nobody")).isNull()
    }
}
