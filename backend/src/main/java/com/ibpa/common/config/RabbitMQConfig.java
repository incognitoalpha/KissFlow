package com.ibpa.common.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String SLA_BREACH_QUEUE = "sla.breach.queue";
    public static final String SLA_BREACH_EXCHANGE = "sla.breach.exchange";
    public static final String SLA_BREACH_ROUTING_KEY = "sla.breach";

    @Bean
    public Queue slaBreachQueue() {
        return new Queue(SLA_BREACH_QUEUE, true);
    }

    @Bean
    public TopicExchange slaBreachExchange() {
        return new TopicExchange(SLA_BREACH_EXCHANGE);
    }

    @Bean
    public Binding slaBreachBinding() {
        return BindingBuilder
                .bind(slaBreachQueue())
                .to(slaBreachExchange())
                .with(SLA_BREACH_ROUTING_KEY);
    }

    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
