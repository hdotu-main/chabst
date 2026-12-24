package com.dongd.oms.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class RabbitMQConfig {

    public static final String DELAY_EXCHANGE = "delay.exchange";
    public static final String DELAY_QUEUE = "delay.queue";
    public static final String DELAY_ROUTING_KEY = "delay.key";
    public static final String CANCEL_EXCHANGE = "chabst.direct";
    public static final String CANCEL_QUEUE = "cancel-order.queue";
    public static final String CANCEL_ROUTING_KEY = "cancel-order";

    @Bean
    public Queue delayQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", CANCEL_EXCHANGE);
        args.put("x-dead-letter-routing-key", CANCEL_ROUTING_KEY);
        args.put("x-message-ttl", 1000 * 60 * 30);
        return new Queue(DELAY_QUEUE, true, false, false, args);
    }

    @Bean
    public DirectExchange delayExchange() {
        return new DirectExchange(DELAY_EXCHANGE);
    }

    @Bean
    public Binding delayBinding() {
        return BindingBuilder.bind(delayQueue()).to(delayExchange()).with(DELAY_ROUTING_KEY);
    }

    @Bean
    public Queue cancelOrderQueue() {
        return new Queue(CANCEL_QUEUE, true);
    }

    @Bean
    public DirectExchange cancelExchange() {
        return new DirectExchange(CANCEL_EXCHANGE);
    }

    @Bean
    public Binding cancelOrderBinding() {
        return BindingBuilder.bind(cancelOrderQueue()).to(cancelExchange()).with(CANCEL_ROUTING_KEY);
    }
}
