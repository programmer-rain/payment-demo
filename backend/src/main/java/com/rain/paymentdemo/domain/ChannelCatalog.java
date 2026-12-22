/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.domain;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class ChannelCatalog {

    public record ChannelDefinition(
            String code,
            String label,
            String description,
            boolean enabled,
            long minFen,
            long maxFen,
            ChannelKind kind
    ) {
    }

    private static final Map<String, ChannelDefinition> CHANNELS = List.of(
            new ChannelDefinition("MOCK_WECHAT", "模拟微信支付", "支持成功、失败、丢回调、超时和乱序回调场景", true, 1, 1_000_000, ChannelKind.MOCK),
            new ChannelDefinition("MOCK_ALIPAY", "模拟支付宝", "使用同一套本地模拟渠道与签名回调", true, 1, 1_000_000, ChannelKind.MOCK),
            new ChannelDefinition("BALANCE", "余额支付", "演示数据库原子条件扣减与余额账本", true, 1, 500_000, ChannelKind.BALANCE)
    ).stream().collect(Collectors.toUnmodifiableMap(ChannelDefinition::code, Function.identity()));

    private ChannelCatalog() {
    }

    public static List<ChannelDefinition> all() {
        return CHANNELS.values().stream().toList();
    }

    public static ChannelDefinition find(String code) {
        return CHANNELS.get(code);
    }
}
