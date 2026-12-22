/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo;

import com.rain.paymentdemo.web.PaymentContracts.CreatePaymentRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "payment.scheduling.enabled=false")
@AutoConfigureMockMvc
class PaymentApiIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @Test
    void catalogsAndHealthMatchTheContract() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].code").isString())
                .andExpect(jsonPath("$[0].priceFen").isString());

        mockMvc.perform(get("/api/payments/channels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].minFen").isNumber())
                .andExpect(jsonPath("$[0].kind").isString());

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void createIgnoresClientAmountAndReturnsRfc7807OnChangedIdempotentRequest() throws Exception {
        String key = "API-" + UUID.randomUUID();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("merchantOrderNo", "API-M-" + UUID.randomUUID());
        body.put("userId", "demo-user");
        body.put("productCode", "PAYMENT_BASICS");
        body.put("quantity", 1);
        body.put("channel", "MOCK_WECHAT");
        body.put("amountFen", "1");

        mockMvc.perform(post("/api/payments")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amountFen").value("1990"))
                .andExpect(jsonPath("$.currency").value("CNY"))
                .andExpect(jsonPath("$.refundedAmountFen").value("0"))
                .andExpect(jsonPath("$.createdAt").isString())
                .andExpect(jsonPath("$.updatedAt").isString())
                .andExpect(jsonPath("$.version").isNumber());

        body.put("quantity", 2);
        mockMvc.perform(post("/api/payments")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(body)))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"))
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void missingIdempotencyHeaderIsAProblemDetail() throws Exception {
        CreatePaymentRequest request = new CreatePaymentRequest("M-" + UUID.randomUUID(), "demo-user",
                "PAYMENT_BASICS", 1, "MOCK_WECHAT");

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MISSING_REQUEST_HEADER"));
    }

    @Test
    void frontendOriginOnPort80IsAllowedByCors() throws Exception {
        mockMvc.perform(options("/api/products")
                        .header(HttpHeaders.ORIGIN, "http://localhost")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .with(request -> {
                            request.setServerPort(8080);
                            return request;
                        }))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost"));

        mockMvc.perform(options("/api/payments")
                        .header(HttpHeaders.ORIGIN, "http://127.0.0.1")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS,
                                "Content-Type,Idempotency-Key,X-Trace-Id")
                        .with(request -> {
                            request.setServerPort(8080);
                            return request;
                        }))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://127.0.0.1"));
    }
}
