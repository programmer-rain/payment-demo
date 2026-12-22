/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import com.rain.paymentdemo.PaymentProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;

@Component
public class HmacCallbackSigner {

    private final PaymentProperties properties;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public HmacCallbackSigner(PaymentProperties properties, ObjectMapper objectMapper, Clock clock) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    public SignedCallback sign(CallbackPayload payload) {
        try {
            String rawBody = objectMapper.writeValueAsString(payload);
            String timestamp = Long.toString(Instant.now(clock).getEpochSecond());
            String nonce = OrderNumbers.nonce();
            return new SignedCallback(rawBody, timestamp, nonce, hmac(timestamp, nonce, rawBody));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialize callback", e);
        }
    }

    public void verify(String rawBody, String timestamp, String nonce, String signature) {
        if (nonce == null || nonce.isBlank() || nonce.length() > 80) {
            throw BusinessException.unauthorized("INVALID_NONCE", "nonce 缺失或长度非法");
        }
        long callbackTime;
        try {
            callbackTime = Long.parseLong(timestamp);
        } catch (NumberFormatException | NullPointerException e) {
            throw BusinessException.unauthorized("INVALID_TIMESTAMP", "timestamp 必须为 Unix 秒时间戳");
        }
        long now = Instant.now(clock).getEpochSecond();
        long skew = properties.callbackMaxSkewSeconds();
        if (callbackTime < now - skew || callbackTime > now + skew) {
            throw BusinessException.unauthorized("CALLBACK_EXPIRED", "回调时间戳超出允许时间窗");
        }
        byte[] expected = hmac(timestamp, nonce, rawBody).getBytes(StandardCharsets.UTF_8);
        byte[] actual = signature == null ? new byte[0]
                : signature.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expected, actual)) {
            throw BusinessException.unauthorized("INVALID_SIGNATURE", "HMAC-SHA256 验签失败");
        }
    }

    private String hmac(String timestamp, String nonce, String rawBody) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(properties.hmacSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String content = timestamp + "\n" + nonce + "\n" + rawBody;
            return HexFormat.of().formatHex(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("Cannot calculate HMAC-SHA256", e);
        }
    }
}
