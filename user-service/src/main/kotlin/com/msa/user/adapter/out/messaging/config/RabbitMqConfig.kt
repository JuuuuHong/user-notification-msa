package com.msa.user.adapter.out.messaging.config

import com.fasterxml.jackson.databind.JavaType
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.amqp.core.MessageProperties
import org.springframework.amqp.core.TopicExchange
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper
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
    fun messageConverter(objectMapper: ObjectMapper): MessageConverter =
        Jackson2JsonMessageConverter(objectMapper).apply {
            javaTypeMapper = object : DefaultJackson2JavaTypeMapper() {
                override fun fromJavaType(javaType: JavaType, properties: MessageProperties) {
                }
            }
        }
}
