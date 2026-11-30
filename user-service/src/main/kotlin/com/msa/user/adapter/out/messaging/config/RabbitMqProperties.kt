package com.msa.user.adapter.out.messaging.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app.rabbitmq")
data class RabbitMqProperties(
    val exchange: String,
    val routingKey: RoutingKey
) {
    data class RoutingKey(
        val userCreated: String
    )
}
