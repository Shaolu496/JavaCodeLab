package com.example.demo.payment.gateway;

import com.example.demo.payment.Payment;
import com.example.demo.payment.Service.PaymentRecordService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service("mock")
public class MockGateway implements PaymentGateway {

    private final PaymentRecordService paymentRecordService;

    public MockGateway(PaymentRecordService paymentRecordService) {
        this.paymentRecordService = paymentRecordService;
    }

    @Override
    @Transactional
    public String createPayment(UUID orderId, Long amount) {
        // 建立 Pending 紀錄
        Payment payment = paymentRecordService.createPayment(orderId, amount, "mock", UUID.randomUUID().toString());

        // 模擬支付：隨機成功/失敗
        boolean success = Math.random() > 0.2;
        if (success) {
            paymentRecordService.markPaymentSuccess("mock", payment.getExternalRef());
            return "MOCK_SUCCESS";
        } else {
            paymentRecordService.markPaymentFailed("mock", payment.getExternalRef());
            return "MOCK_FAILED";
        }
    }

    @Override
    public void handleCallback(String payload, Map<String, String> headers) {
        // mock 模式不需要
    }
}
