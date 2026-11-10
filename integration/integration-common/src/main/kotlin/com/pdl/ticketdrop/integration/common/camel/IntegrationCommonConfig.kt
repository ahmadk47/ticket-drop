package com.pdl.ticketdrop.integration.common.camel

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Configuration

@Configuration
@EnableConfigurationProperties(TransportRetryProperties::class)
class IntegrationCommonConfig
