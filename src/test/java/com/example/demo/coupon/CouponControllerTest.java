package com.example.demo.coupon;

import com.example.demo.coupon.dto.CreateCouponReq;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CouponControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createCoupon_success() throws Exception {
        String code = "TEST" + UUID.randomUUID().toString().substring(0,8);

        var req = new CreateCouponReq(
                code,
                CouponType.AMOUNT,
                new BigDecimal("50.00"),
                true,
                null,
                null,
                null
        );

        mockMvc.perform(post("/api/v1/coupons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.value").value(50.00))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void createCoupon_fail_validation() throws Exception {
        var req = new CreateCouponReq(
                "",   // code 空白 → 驗證失敗
                CouponType.AMOUNT,
                new BigDecimal("50.00"),
                true,
                null,
                null,
                null
        );

        mockMvc.perform(post("/api/v1/coupons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }
}
