package com.example.seckill.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Value("${seckill.order-queue}")
    private String queueName;

    @Value("${seckill.order-exchange}")
    private String exchangeName;

    @Value("${seckill.order-routing-key}")
    private String routingKey;

    @Bean
    public Queue orderQueue() {
        // durable=true：队列持久化，Broker重启后队列本身不丢
        return new Queue(queueName, true);
    }

    @Bean
    public DirectExchange orderExchange() {
        return new DirectExchange(exchangeName);
    }

    @Bean
    public Binding binding(Queue orderQueue, DirectExchange orderExchange) {
        return BindingBuilder.bind(orderQueue).to(orderExchange).with(routingKey);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        // 用JSON而不是Java默认序列化：跨语言可读、方便调试、避免序列化版本兼容问题
        return new Jackson2JsonMessageConverter();
    }
}
