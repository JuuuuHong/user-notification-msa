package com.msa.notification.adapter.`in`.messaging.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app.rabbitmq")
data class RabbitMqProperties(
    val exchange: String,
    val dlx: String,
    val queue: Queue,
    val routingKey: RoutingKey
) {
    data class Queue(
        val userCreated: String,
        val userCreatedDlq: String
    )

    data class RoutingKey(
        val userCreated: String,
        val userCreatedDlq: String
    )
}
