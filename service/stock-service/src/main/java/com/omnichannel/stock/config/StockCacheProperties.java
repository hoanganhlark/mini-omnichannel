package com.omnichannel.stock.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.stock.cache")
public record StockCacheProperties(String keyPrefix, Duration ttl) {
}
