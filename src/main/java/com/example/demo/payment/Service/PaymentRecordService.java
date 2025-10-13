package com.example.demo.payment.Service;

import com.example.demo.order.Order;
import com.example.demo.order.OrderRepository;
import com.example.demo.order.OrderStatus;
import com.example.demo.payment.Payment;
import com.example.demo.payment.PaymentRepository;
import com.example.demo.payment.PaymentStatus;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class PaymentRecordService {

    private final OrderRepository orderRepo;
    private final PaymentRepository paymentRepo;

    public PaymentRecordService(OrderRepository orderRepo, PaymentRepository paymentRepo) {
        this.orderRepo = orderRepo;
        this.paymentRepo = paymentRepo;
    }

    @Transactional
    public Payment createPayment(UUID orderId, Long amount, String provider, String externalRef) {
        Order order = orderRepo.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));

        Payment payment = new Payment();
        payment.setOrderId(order.getId());
        payment.setAmount(order.getGrandTotal());
        payment.setProvider(provider);
        payment.setExternalRef(externalRef);
        payment.setStatus(PaymentStatus.PENDING);

        return paymentRepo.save(payment);
    }

    @Transactional
    public void markPaymentSuccess(String provider, String externalRef) {
        Payment payment = paymentRepo.findByProviderAndExternalRef(provider, externalRef)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));

        payment.setStatus(PaymentStatus.SUCCESS);
        paymentRepo.save(payment);

        Order order = orderRepo.findById(payment.getOrderId())
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + payment.getOrderId()));
        order.setOrderStatus(OrderStatus.PAID);
        orderRepo.save(order);
    }

    @Transactional
    public void markPaymentFailed(String provider, String externalRef) {
        Payment payment = paymentRepo.findByProviderAndExternalRef(provider, externalRef)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));

        payment.setStatus(PaymentStatus.FAILED);
        paymentRepo.save(payment);
    }
}


