package com.example.demo.payment;

import com.example.demo.payment.Service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/{provider}/{orderId}")
    public Map<String, String> pay(@PathVariable String provider, @PathVariable UUID orderId) {
        String result = paymentService.pay(provider, orderId);
        return Map.of("result", result);
    }

    @PostMapping("/{provider}/callback")
    public ResponseEntity<String> callback(@PathVariable String provider,
                                           @RequestBody String payload,
                                           @RequestHeader Map<String, String> headers) {
        paymentService.handleCallback(provider, payload, headers);
        return ResponseEntity.ok("ok");
    }
}

