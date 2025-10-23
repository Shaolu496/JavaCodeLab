package com.example.demo.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE_NAME = "order.exchange";
    public static final String QUEUE_NAME = "order.created.queue";
    public static final String ROUTING_KEY = "order.created";

    // Stock reserve exchange/queue/routing key
    public static final String STOCK_EXCHANGE = "stock.exchange";
    public static final String STOCK_RESERVE_QUEUE = "stock.reserve.queue";
    public static final String STOCK_RESERVE_ROUTING_KEY = "stock.reserve";

    // Dead-letter for stock reserve
    public static final String STOCK_DLX = "stock.dlx.exchange";
    public static final String STOCK_DLQ = "stock.reserve.dlq";
    public static final String STOCK_DLQ_ROUTING_KEY = "stock.reserve.dlq";

    @Bean
    public TopicExchange orderExchange() {
        return new TopicExchange(EXCHANGE_NAME);
    }

    @Bean
    public Queue orderQueue() {
        return new Queue(QUEUE_NAME, true);
    }

    @Bean
    public Binding binding(Queue orderQueue, TopicExchange orderExchange) {
        return BindingBuilder.bind(orderQueue).to(orderExchange).with(ROUTING_KEY);
    }

    @Bean
    public TopicExchange stockExchange() {
        return new TopicExchange(STOCK_EXCHANGE);
    }

    @Bean
    public TopicExchange stockDlxExchange() {
        return new TopicExchange(STOCK_DLX);
    }

    @Bean
    public Queue stockReserveQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", STOCK_DLX);
        args.put("x-dead-letter-routing-key", STOCK_DLQ_ROUTING_KEY);
        return new Queue(STOCK_RESERVE_QUEUE, true, false, false, args);
    }

    @Bean
    public Queue stockDlq() {
        return new Queue(STOCK_DLQ, true);
    }

    @Bean
    public Binding stockBinding(Queue stockReserveQueue, TopicExchange stockExchange) {
        return BindingBuilder.bind(stockReserveQueue).to(stockExchange).with(STOCK_RESERVE_ROUTING_KEY);
    }

    @Bean
    public Binding stockDlxBinding(Queue stockDlq, TopicExchange stockDlxExchange) {
        return BindingBuilder.bind(stockDlq).to(stockDlxExchange).with(STOCK_DLQ_ROUTING_KEY);
    }

    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter messageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter);
        return template;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory, MessageConverter messageConverter) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(messageConverter);
        // Don't requeue rejected messages by default (business failures should be acked in listener)
        factory.setDefaultRequeueRejected(false);
        return factory;
    }
}
