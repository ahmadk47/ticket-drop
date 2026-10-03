package com.pdl.ticketdrop.controller

import com.pdl.ticketdrop.controller.exception.GlobalExceptionHandler
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.SerializationFeature
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.setup.MockMvcBuilders

/** Standalone MockMvc with Spring Boot's JSON defaults (ISO-8601 dates). */
fun standaloneMockMvc(vararg controllers: Any): MockMvc {
    val objectMapper = Jackson2ObjectMapperBuilder.json()
        .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        .build<ObjectMapper>()
    return MockMvcBuilders.standaloneSetup(*controllers)
        .setControllerAdvice(GlobalExceptionHandler())
        .setMessageConverters(MappingJackson2HttpMessageConverter(objectMapper))
        .build()
}
