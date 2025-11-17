package com.example.demo.order;

import com.example.demo.coupon.Coupon;
import com.example.demo.coupon.CouponRepository;
import com.example.demo.order.dto.*;
import com.example.demo.product.Product;
import com.example.demo.product.ProductRepository;
import com.example.demo.inventory.StockService;
import com.example.demo.inventory.StockReserveMessage;
import com.example.demo.inventory.StockReservePublisher;
import com.example.demo.inventory.dto.ReserveStockReq;
import com.example.demo.common.outbox.OutboxEvent;
import com.example.demo.common.outbox.OutboxEventRepository;
import com.example.demo.common.outbox.OutboxPublisher;
import com.example.demo.config.RabbitConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Service
public class OrderService {
    private final OrderRepository orderRepo;
    private final OrderItemRepository itemRepo;
    private final ProductRepository productRepo;
    private final StockService stockService; // 你之前做的 reserve/release
    private final CouponRepository couponRepo;
    private final StockReservePublisher reservePublisher;

    // New collaborators
    private final OutboxEventRepository outboxRepository;
    private final OutboxPublisher outboxPublisher;
    private final ObjectMapper objectMapper;

    public OrderService(OrderRepository orderRepo,
                        OrderItemRepository itemRepo,
                        ProductRepository productRepo,
                        StockService stockService,
                        CouponRepository couponRepo,
                        StockReservePublisher reservePublisher,
                        OutboxEventRepository outboxRepository,
                        OutboxPublisher outboxPublisher,
                        ObjectMapper objectMapper)
    {
        this.orderRepo = orderRepo;
        this.itemRepo = itemRepo;
        this.productRepo = productRepo;
        this.stockService = stockService;
        this.couponRepo = couponRepo;
        this.reservePublisher = reservePublisher;
        this.outboxRepository = outboxRepository;
        this.outboxPublisher = outboxPublisher;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Order create(CreateOrderReq req) {
        // 1) 先把所有 product 查出來（避免重複打 DB）
        List<UUID> productIds = req.items().stream()
                .map(i -> i.productId())
                .distinct()
                .toList();

        List<Product> productList = productRepo.findAllById(productIds);

        // 檢查是否有缺的 product
        if (productList.size() != productIds.size()) {
            Set<UUID> foundIds = productList.stream().map(Product::getId).collect(java.util.stream.Collectors.toSet());
            List<UUID> missing = productIds.stream().filter(id -> !foundIds.contains(id)).toList();
            throw new IllegalArgumentException("Product not found: " + missing);
        }

        // 轉成 Map<UUID, Product>
        Map<UUID, Product> products = productList.stream()
                .collect(java.util.stream.Collectors.toMap(Product::getId, p -> p));

        // 2) 計算金額（移除同步保留庫存，改為之後發 MQ）
        BigDecimal itemsTotal = BigDecimal.ZERO;
        for (var it : req.items()) {
            var p = products.get(it.productId());
            itemsTotal = itemsTotal.add(p.getPrice().multiply(BigDecimal.valueOf(it.qty())));
        }

        // 3) 建立 order（先 PENDING_RESERVE 狀態）
        Order order = new Order();
        order.setOrderStatus(OrderStatus.PENDING_RESERVE);
        order.setItemsTotal(itemsTotal);
        order.setDiscountTotal(BigDecimal.ZERO);
        order.setGrandTotal(itemsTotal);
        var saved = orderRepo.save(order);

        // 4) 建立 order items（batch save）
        List<OrderItem> itemsToSave = new ArrayList<>();
        UUID orderId = saved.getId();

        for (var it : req.items()) {
            var p = products.get(it.productId());
            var oi = new OrderItem();
            oi.setOrderId(orderId);
            oi.setProductId(p.getId());
            oi.setQty(it.qty());
            oi.setUnitPrice(p.getPrice());
            oi.setSubtotal(p.getPrice().multiply(BigDecimal.valueOf(it.qty())));
            itemsToSave.add(oi);
        }
        itemRepo.saveAll(itemsToSave);

        // 5) Build lines and prepare message
        List<StockReserveMessage.StockReserveLine> lines = req.items().stream()
                .map(it -> new StockReserveMessage.StockReserveLine(it.productId(), it.qty()))
                .toList();

        String requestId = UUID.randomUUID().toString();
        var msg = new StockReserveMessage(saved.getId(), lines, requestId, Instant.now());

        // persist requestId in the order for traceability and idempotency
        saved.setReserveRequestId(requestId);
        orderRepo.save(saved);

        // Persist an OutboxEvent in the same transaction and schedule publish after commit
        try {
            String payload = objectMapper.writeValueAsString(msg);
            OutboxEvent outbox = new OutboxEvent("Order", saved.getId().toString(), "StockReserve", payload);
            outboxRepository.save(outbox);
            outboxPublisher.publishAfterCommit(outbox, RabbitConfig.STOCK_EXCHANGE, RabbitConfig.STOCK_RESERVE_ROUTING_KEY);
        } catch (Exception e) {
            throw new RuntimeException("failed to serialize outbox message", e);
        }

        return saved;
    }

    public Order getById(java.util.UUID id) {
        return orderRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
    }

    @Transactional()
    public OrderDetailRes getOrderDetail(UUID id) {
        // 1. 查詢訂單
        Order order = orderRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + id));

        // 2. 查詢訂單明細
        List<OrderItem> items = itemRepo.findByOrderId(id);

        // 3. 組裝 items → OrderItemRes
        List<OrderItemRes> itemDtos = items.stream().map(it -> {
            Product p = productRepo.findById(it.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException("Product not found: " + it.getProductId()));

            return new OrderItemRes(
                    p.getId(),
                    p.getName(),
                    it.getQty(),
                    it.getUnitPrice(),
                    it.getSubtotal()
            );
        }).toList();

        // 4. 回傳 OrderDetailRes
        return new OrderDetailRes(
                order.getId(),
                order.getOrderStatus().name(), // 如果是 enum 要記得轉成字串
                order.getItemsTotal(),
                order.getDiscountTotal(),
                order.getGrandTotal(),
                itemDtos
        );
    }

    @Transactional
    public CancelOrderRes cancelOrder(UUID orderId) {
        // 1. 找訂單
        Order order = orderRepo.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));

        // 2. 檢查狀態
        if (order.getOrderStatus() != OrderStatus.CREATED) {
            throw new IllegalStateException("Only CREATED orders can be canceled.");
        }

        // 3. 找明細，釋放庫存
        List<OrderItem> items = itemRepo.findByOrderId(orderId);
        for (OrderItem item : items) {
            stockService.release(item.getProductId(), new ReserveStockReq(item.getQty()));
        }

        // 4. 更新狀態
        order.setOrderStatus(OrderStatus.CANCELED);
        orderRepo.save(order);

        return new CancelOrderRes(order.getId(), order.getOrderStatus().name());
    }

    @Transactional
    public Order applyCoupon(UUID id,ApplyCouponReq req) {
        //1.找訂單
        Order order =  orderRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + id));

        //2.找cpupon
        Coupon coupon = couponRepo.findByCode(req.code()).orElseThrow(()-> new IllegalArgumentException("Coupon not found: " + req.code()));

        //3.驗證
        if(!coupon.isActive()) {
            throw new IllegalStateException("Coupon is not active");
        }
        if (coupon.getValidFrom().isAfter(Instant.now()) ||
                coupon.getValidTo().isBefore(Instant.now())) {
            throw new IllegalStateException("Coupon expired or not valid yet");
        }
        if (order.getItemsTotal().compareTo(coupon.getMinAmount()) < 0) {
            throw new IllegalStateException("Order not eligible for this coupon");
        }

        // 4. 計算折扣
        BigDecimal discount = coupon.getValue();
        if (discount.compareTo(order.getItemsTotal()) > 0) {
            discount = order.getItemsTotal(); // 避免 grandTotal < 0
        }

        order.setDiscountTotal(discount);
        order.setGrandTotal(order.getItemsTotal().subtract(discount));
        order.setCouponCode(coupon.getCode());
        order.setCouponId(coupon.getId());

        return orderRepo.save(order);


    }
}
