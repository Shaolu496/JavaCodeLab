package com.example.demo.stock;

import com.example.demo.order.Order;
import com.example.demo.order.OrderRepository;
import com.example.demo.order.OrderStatus;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import static com.example.demo.config.RabbitConfig.STOCK_RESERVE_QUEUE;

@Service
public class StockReserveListener {
    private final StockService stockService;
    private final OrderRepository orderRepository;
    private final ProductStockRepository productStockRepository;

    public StockReserveListener(StockService stockService, OrderRepository orderRepository, ProductStockRepository productStockRepository) {
        this.stockService = stockService;
        this.orderRepository = orderRepository;
        this.productStockRepository = productStockRepository;
    }

    @RabbitListener(queues = STOCK_RESERVE_QUEUE)
    @Transactional
    public void handle(StockReserveMessage msg) {
        System.out.println("📥 收到 stock.reserve 訊息: " + msg);

        // Lock the order row
        Optional<Order> opt = orderRepository.findByIdForUpdate(msg.orderId());
        if (opt.isEmpty()) {
            System.out.println("訂單不存在: " + msg.orderId());
            return;
        }

        Order order = opt.get();

        // idempotency: process only if order is PENDING_RESERVE and reserveRequestId matches message requestId
        if (order.getOrderStatus() != OrderStatus.PENDING_RESERVE) {
            System.out.println("訂單狀態非 PENDING_RESERVE，跳過: " + order.getId() + " status=" + order.getOrderStatus());
            return;
        }

        if (order.getReserveRequestId() == null || !order.getReserveRequestId().equals(msg.requestId())) {
            System.out.println("reserveRequestId 不符合或為空，跳過: order.reserveRequestId=" + order.getReserveRequestId() + " msg.requestId=" + msg.requestId());
            return;
        }

        // collect product ids
        List<UUID> productIds = msg.lines().stream()
                .map(StockReserveMessage.StockReserveLine::productId)
                .distinct()
                .toList();

        // load and pessimistically lock all product stocks required
        List<ProductStock> stocks = productStockRepository.findAllByProductIdIn(productIds);
        Map<UUID, ProductStock> stockMap = stocks.stream().collect(Collectors.toMap(ProductStock::getProductId, s -> s));

        // check availability for all lines
        for (StockReserveMessage.StockReserveLine line : msg.lines()) {
            ProductStock s = stockMap.get(line.productId());
            if (s == null) {
                // missing stock row -> treat as failure
                System.out.println("找不到產品庫存: " + line.productId());
                order.setOrderStatus(OrderStatus.RESERVE_FAILED);
                orderRepository.save(order);
                return;
            }
            if (s.getAvailable() < line.qty()) {
                System.out.println("庫存不足 for product " + line.productId() + ": need=" + line.qty() + " available=" + s.getAvailable());
                order.setOrderStatus(OrderStatus.RESERVE_FAILED);
                orderRepository.save(order);
                return;
            }
        }

        // All available -> update allocated for each product (atomic within this transaction)
        for (StockReserveMessage.StockReserveLine line : msg.lines()) {
            ProductStock s = stockMap.get(line.productId());
            s.setAllocated(s.getAllocated() + line.qty());
        }

        productStockRepository.saveAll(stocks);

        // update order status to CREATED
        order.setOrderStatus(OrderStatus.CREATED);
        orderRepository.save(order);

        System.out.println("訂單庫存保留成功: " + order.getId());
    }
}
