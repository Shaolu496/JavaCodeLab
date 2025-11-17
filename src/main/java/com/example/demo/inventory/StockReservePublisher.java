package com.example.demo.inventory;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import static com.example.demo.config.RabbitConfig.*;

@Service
public class StockReservePublisher {
    private final RabbitTemplate rabbitTemplate;

    public StockReservePublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(StockReserveMessage msg) {
        rabbitTemplate.convertAndSend(STOCK_EXCHANGE, STOCK_RESERVE_ROUTING_KEY, msg);
        System.out.println("📤 發送 stock.reserve 訊息: " + msg);
    }
}

