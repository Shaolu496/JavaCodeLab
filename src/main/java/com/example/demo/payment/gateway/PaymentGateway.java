package com.example.demo.payment.gateway;

import java.util.Map;
import java.util.UUID;

public interface PaymentGateway {
    /**
     * 建立支付交易
     * @param orderId 訂單 ID
     * @param amount 金額 (分)
     * @return clientSecret 或跳轉 URL
     */
    String createPayment(UUID orderId, Long amount);

    /**
     * 處理第三方金流回呼
     */
    void handleCallback(String payload, Map<String, String> headers);

}
