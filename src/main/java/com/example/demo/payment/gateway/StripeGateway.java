package com.example.demo.payment.gateway;
import com.stripe.net.ApiResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.example.demo.payment.Service.PaymentRecordService;
import com.stripe.Stripe;
import com.stripe.model.Event;
import com.stripe.model.PaymentIntent;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import com.stripe.param.checkout.SessionCreateParams;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service("stripe")
public class StripeGateway implements PaymentGateway {

    private final PaymentRecordService paymentRecordService;
    @Value("${stripe.webhook.secret}")
    private String endpointSecret;
    private static final Logger log = LoggerFactory.getLogger(StripeGateway.class);


    public StripeGateway(@Value("${stripe.secret-key}") String secretKey,PaymentRecordService paymentRecordService) {
        Stripe.apiKey = secretKey;
        this.paymentRecordService = paymentRecordService;
    }

    @Override
    public String createPayment(UUID orderId, Long amount) {
        try {
            SessionCreateParams params = SessionCreateParams.builder()
                    .setMode(SessionCreateParams.Mode.PAYMENT)
                    .setSuccessUrl("https://your-domain.com/payment/success?session_id={CHECKOUT_SESSION_ID}")
                    .setCancelUrl("https://your-domain.com/payment/cancel")
                    .addLineItem(
                            SessionCreateParams.LineItem.builder()
                                    .setQuantity(1L)
                                    .setPriceData(
                                            SessionCreateParams.LineItem.PriceData.builder()
                                                    .setCurrency("usd")
                                                    .setUnitAmount(amount)
                                                    .setProductData(
                                                            SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                                                    .setName("Order " + orderId)
                                                                    .build()
                                                    )
                                                    .build()
                                    )
                                    .build()
                    )
                    .build();


            // ⚠️ 用 paymentIntent 當 externalRef，而不是 sessionId
            Session session = Session.create(params);

            // 存 sessionId (cs_xxx)，不是 paymentIntentId
            paymentRecordService.createPayment(orderId, amount, "stripe", session.getId());

            return session.getUrl(); // 回傳給前端的仍然是 checkoutUrl

        } catch (Exception e) {
            throw new RuntimeException("Stripe create checkout session failed", e);
        }
    }

    @Override
    public void handleCallback(String payload, Map<String, String> headers) {
        try {
            String sigHeader = headers.get("stripe-signature");
            Event event = Webhook.constructEvent(payload, sigHeader, endpointSecret);

            System.out.println(">>> Stripe Event received: type=" + event.getType() + ", id=" + event.getId());

            if ("checkout.session.completed".equals(event.getType())) {
                event.getDataObjectDeserializer().getObject().ifPresentOrElse(obj -> {
                    Session session = (Session) obj;
                    System.out.println(">>> Checkout session completed, sessionId=" + session.getId());
                    paymentRecordService.markPaymentSuccess("stripe", session.getId()); // ✅ 用 sessionId
                }, () -> {
                    System.out.println(">>> Could not deserialize checkout.session.completed, using fallback");
                    String rawJson = event.getDataObjectDeserializer().getRawJson();
                    Session session = ApiResource.GSON.fromJson(rawJson, Session.class);
                    paymentRecordService.markPaymentSuccess("stripe", session.getId());
                });
            } else {
                System.out.println(">>> Unhandled Stripe event type: " + event.getType());
            }

        } catch (Exception e) {
            throw new RuntimeException("Stripe callback error", e);
        }

    }
}
