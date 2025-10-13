package com.example.demo.payment.Service;

import com.example.demo.order.Order;
import com.example.demo.order.OrderRepository;
import com.example.demo.payment.gateway.PaymentGateway;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentService {

    private final Map<String, PaymentGateway> gateways;
    private final OrderRepository orderRepo;

    public PaymentService(Map<String, PaymentGateway> gateways, OrderRepository orderRepo) {
        this.gateways = gateways;
        this.orderRepo = orderRepo;
    }

    public String pay(String provider, UUID orderId) {
        Order order = orderRepo.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));

        BigDecimal amount = order.getGrandTotal(); // 訂單金額
        PaymentGateway gateway = gateways.get(provider);
        if (gateway == null) {
            throw new IllegalArgumentException("Unsupported provider: " + provider);
        }
        return gateway.createPayment(orderId, amount.longValue()); // Stripe 需要 long (cents)
    }

    public void handleCallback(String provider, String payload, Map<String, String> headers) {
        PaymentGateway gateway = gateways.get(provider);
        if (gateway == null) {
            throw new IllegalArgumentException("Unsupported provider: " + provider);
        }
        gateway.handleCallback(payload, headers);
    }
}


