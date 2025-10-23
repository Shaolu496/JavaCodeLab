package com.example.demo.order;

import com.example.demo.order.dto.ApplyCouponReq;
import com.example.demo.order.dto.CancelOrderRes;
import com.example.demo.order.dto.CreateOrderReq;
import com.example.demo.order.dto.OrderDetailRes;
import com.example.demo.order.event.OrderCreatedEvent;
import com.example.demo.order.event.OrderEventPublisher;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderService svc;
    private final OrderEventPublisher publisher;
    public OrderController(OrderService  svc, OrderEventPublisher publisher) {
        this.publisher = publisher;
        this.svc = svc;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Order create(@Valid @RequestBody CreateOrderReq req) {
        return svc.create(req);
    }

    @GetMapping("/{id}")
    public Order getOne(@PathVariable java.util.UUID id) {
        OrderCreatedEvent event = new OrderCreatedEvent(
                UUID.randomUUID(), UUID.randomUUID(), 1234.0
        );
        publisher.publishOrderCreated(event);

        return svc.getById(id); // 下面加個輔助方法
    }

    // 查詢訂單詳情
    @GetMapping("/{id}/detail")
    public OrderDetailRes getOrderDetail(@PathVariable UUID id) {
        return svc.getOrderDetail(id);
    }

    @PutMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.OK)
    public CancelOrderRes cancel(@PathVariable UUID id) {
        return svc.cancelOrder(id);
    }

    @PutMapping("/{id}/apply-coupon")
    @ResponseStatus(HttpStatus.OK)
    public Order applyCoupon(@PathVariable UUID id,
                             @Valid @RequestBody ApplyCouponReq req) {
        return svc.applyCoupon(id, req);
    }
}
