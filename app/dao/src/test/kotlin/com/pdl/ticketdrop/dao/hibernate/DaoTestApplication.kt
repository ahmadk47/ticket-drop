package com.pdl.ticketdrop.dao.hibernate

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.autoconfigure.domain.EntityScan

@SpringBootApplication
@EntityScan("com.pdl.ticketdrop.entities")
class DaoTestApplication
