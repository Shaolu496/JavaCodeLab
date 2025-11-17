package com.example.demo.order.event;

import com.example.demo.inventory.StockService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import static com.example.demo.config.RabbitConfig.*;

@Service
public class OrderEventConsumer {

    private final StockService stockService;

    public OrderEventConsumer(StockService stockService) {
        this.stockService = stockService;
    }

    @RabbitListener(queues = QUEUE_NAME)
    public void handleOrderCreated(OrderCreatedEvent event) {
        System.out.println("📥 收到訂單事件：" + event);
        // TODO: 這裡可以放「扣庫存」或「發通知」的邏輯
    }
}
