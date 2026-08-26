package com.omnichannel.stock.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.omnichannel.stock.config.StockCacheProperties;
import com.omnichannel.stock.dto.StockResponse;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class StockCacheService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final StockCacheProperties properties;

    public StockCacheService(StringRedisTemplate redisTemplate, StockCacheProperties properties) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
    }

    public Optional<StockResponse> get(String productCode) {
        try {
            String cachedStock = redisTemplate.opsForValue().get(stockKey(productCode));
            if (cachedStock == null) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(cachedStock, StockResponse.class));
        } catch (DataAccessException | JsonProcessingException exception) {
            evict(productCode);
            return Optional.empty();
        }
    }

    public void put(StockResponse stockResponse) {
        try {
            redisTemplate.opsForValue().set(
                    stockKey(stockResponse.productCode()),
                    objectMapper.writeValueAsString(stockResponse),
                    properties.ttl()
            );
        } catch (DataAccessException | JsonProcessingException exception) {
            evict(stockResponse.productCode());
        }
    }

    public void evict(String productCode) {
        try {
            redisTemplate.delete(stockKey(productCode));
        } catch (DataAccessException exception) {
            // Cache failures must not block stock writes.
        }
    }

    private String stockKey(String productCode) {
        return properties.keyPrefix() + productCode;
    }
}
