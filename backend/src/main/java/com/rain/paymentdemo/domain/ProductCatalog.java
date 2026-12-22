/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.domain;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class ProductCatalog {

    public record Product(String code, String name, long priceFen) {
    }

    private static final Map<String, Product> PRODUCTS = List.of(
            new Product("PAYMENT_BASICS", "支付核心概念教学包", 1990),
            new Product("IDEMPOTENCY_GUIDE", "幂等与状态机实战指南", 4990),
            new Product("OUTBOX_WORKSHOP", "Outbox 与对账实验手册", 9900)
    ).stream().collect(Collectors.toUnmodifiableMap(Product::code, Function.identity()));

    private ProductCatalog() {
    }

    public static List<Product> all() {
        return PRODUCTS.values().stream().toList();
    }

    public static Product find(String code) {
        return PRODUCTS.get(code);
    }
}
