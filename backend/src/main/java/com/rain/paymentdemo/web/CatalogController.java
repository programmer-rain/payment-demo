/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.web;

import com.rain.paymentdemo.domain.ChannelCatalog;
import com.rain.paymentdemo.domain.ProductCatalog;
import com.rain.paymentdemo.web.PaymentContracts.ChannelView;
import com.rain.paymentdemo.web.PaymentContracts.ProductView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class CatalogController {

    @GetMapping("/products")
    public List<ProductView> products() {
        return ProductCatalog.all().stream()
                .map(product -> new ProductView(product.code(), product.name(), Long.toString(product.priceFen())))
                .toList();
    }

    @GetMapping("/payments/channels")
    public List<ChannelView> channels() {
        return ChannelCatalog.all().stream()
                .map(channel -> new ChannelView(channel.code(), channel.label(), channel.description(),
                        channel.enabled(), channel.minFen(), channel.maxFen(), channel.kind()))
                .toList();
    }
}
