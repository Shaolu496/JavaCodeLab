package com.example.demo.order;

import com.example.demo.coupon.Coupon;
import com.example.demo.coupon.CouponRepository;
import com.example.demo.order.dto.*;
import com.example.demo.product.Product;
import com.example.demo.product.ProductRepository;
import com.example.demo.stock.ProductStockRepository;
import com.example.demo.stock.StockService;
import com.example.demo.stock.dto.ReserveStockReq;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class OrderService {
    private final OrderRepository orderRepo;
    private final OrderItemRepository itemRepo;
    private final ProductRepository productRepo;
    private final StockService stockService; // 你之前做的 reserve/release
    private final ProductStockRepository stockRepo;
    private final CouponRepository couponRepo;

    public OrderService(OrderRepository orderRepo,
                        OrderItemRepository itemRepo,
                        ProductRepository productRepo,
                        StockService stockService,
                        ProductStockRepository stockRepo,
                        CouponRepository couponRepo)
    {
        this.orderRepo = orderRepo;
        this.itemRepo = itemRepo;
        this.productRepo = productRepo;
        this.stockService = stockService;
        this.stockRepo = stockRepo;
        this.couponRepo = couponRepo;
    }

    @Transactional
    public Order create(CreateOrderReq req) {
        // 1) 先把所有 product 查出來（避免重複打 DB）
        Map<UUID, Product> products = new HashMap<>();
        for (var it : req.items()) {
            var p = productRepo.findById(it.productId())
                    .orElseThrow(() -> new IllegalArgumentException("Product not found: " + it.productId()));
            products.put(it.productId(), p);
        }

        // 2) 計算金額 & 保留庫存
        BigDecimal itemsTotal = BigDecimal.ZERO;
        for (var it : req.items()) {
            var p = products.get(it.productId());
            itemsTotal = itemsTotal.add(p.getPrice().multiply(BigDecimal.valueOf(it.qty())));
            // 保留庫存（會驗證可用量，不足時丟 400；併發時丟 409）
            stockService.reserve(it.productId(), new com.example.demo.stock.dto.ReserveStockReq(it.qty()));
        }

        // 3) 建立 order（先 CREATED 狀態）
        Order order = new Order();
        order.setOrderStatus(OrderStatus.CREATED);
        order.setItemsTotal(itemsTotal);
        order.setDiscountTotal(BigDecimal.ZERO);
        order.setGrandTotal(itemsTotal);
        var saved = orderRepo.save(order);

        // 4) 建立 order items
        for (var it : req.items()) {
            var p = products.get(it.productId());
            var oi = new OrderItem();
            oi.setOrderId(saved.getId());
            oi.setProductId(p.getId());
            oi.setQty(it.qty());
            oi.setUnitPrice(p.getPrice());
            oi.setSubtotal(p.getPrice().multiply(BigDecimal.valueOf(it.qty())));
            itemRepo.save(oi);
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
