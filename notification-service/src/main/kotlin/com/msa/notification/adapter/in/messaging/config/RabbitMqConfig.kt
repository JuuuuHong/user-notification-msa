package com.msa.notification.adapter.`in`.messaging.config

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.amqp.core.Binding
import org.springframework.amqp.core.BindingBuilder
import org.springframework.amqp.core.DirectExchange
import org.springframework.amqp.core.Queue
import org.springframework.amqp.core.QueueBuilder
import org.springframework.amqp.core.TopicExchange
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter
import org.springframework.amqp.support.converter.MessageConverter
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
@EnableConfigurationProperties(RabbitMqProperties::class)
class RabbitMqConfig(
    private val rabbitMqProperties: RabbitMqProperties
) {

    @Bean
    fun userEventsExchange(): TopicExchange =
        TopicExchange(rabbitMqProperties.exchange, true, false)

    @Bean
    fun userEventsDeadLetterExchange(): DirectExchange =
        DirectExchange(rabbitMqProperties.dlx, true, false)

    @Bean
    fun userCreatedQueue(): Queue =
        QueueBuilder.durable(rabbitMqProperties.queue.userCreated)
            .deadLetterExchange(rabbitMqProperties.dlx)
            .deadLetterRoutingKey(rabbitMqProperties.routingKey.userCreatedDlq)
            .build()

    @Bean
    fun userCreatedDeadLetterQueue(): Queue =
        QueueBuilder.durable(rabbitMqProperties.queue.userCreatedDlq).build()

    @Bean
    fun userCreatedBinding(
        userCreatedQueue: Queue,
        userEventsExchange: TopicExchange
    ): Binding =
        BindingBuilder
            .bind(userCreatedQueue)
            .to(userEventsExchange)
            .with(rabbitMqProperties.routingKey.userCreated)

    @Bean
    fun userCreatedDeadLetterBinding(
        userCreatedDeadLetterQueue: Queue,
        userEventsDeadLetterExchange: DirectExchange
    ): Binding =
        BindingBuilder
            .bind(userCreatedDeadLetterQueue)
            .to(userEventsDeadLetterExchange)
            .with(rabbitMqProperties.routingKey.userCreatedDlq)

    @Bean
    fun messageConverter(objectMapper: ObjectMapper): MessageConverter =
        Jackson2JsonMessageConverter(objectMapper).apply {
            setAlwaysConvertToInferredType(true)
        }
}
