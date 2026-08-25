package com.omnichannel.stock.service;

import com.omnichannel.stock.dto.CreateStockRequest;
import com.omnichannel.stock.dto.StockResponse;
import com.omnichannel.stock.dto.StockQuantityRequest;
import com.omnichannel.stock.entity.ProcessedEvent;
import com.omnichannel.stock.entity.ProductStock;
import com.omnichannel.stock.event.OrderCreatedItem;
import com.omnichannel.stock.exception.DuplicateProductCodeException;
import com.omnichannel.stock.exception.InsufficientStockException;
import com.omnichannel.stock.exception.ProductStockNotFoundException;
import com.omnichannel.stock.repository.ProductStockRepository;
import com.omnichannel.stock.repository.ProcessedEventRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class StockService {

    private final ProductStockRepository productStockRepository;
    private final ProcessedEventRepository processedEventRepository;

    public StockService(
            ProductStockRepository productStockRepository,
            ProcessedEventRepository processedEventRepository
    ) {
        this.productStockRepository = productStockRepository;
        this.processedEventRepository = processedEventRepository;
    }

    @Transactional
    public StockResponse create(CreateStockRequest request) {
        if (productStockRepository.existsByProductCode(request.productCode())) {
            throw new DuplicateProductCodeException(request.productCode());
        }

        ProductStock stock = new ProductStock(
                request.productCode(),
                request.productName(),
                request.quantity()
        );

        try {
            return StockResponse.from(productStockRepository.saveAndFlush(stock));
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateProductCodeException(request.productCode());
        }
    }

    @Transactional(readOnly = true)
    public StockResponse getByProductCode(String productCode) {
        return productStockRepository.findByProductCode(productCode)
                .map(StockResponse::from)
                .orElseThrow(() -> new ProductStockNotFoundException(productCode));
    }

    @Transactional
    public StockResponse reserve(String productCode, StockQuantityRequest request) {
        ProductStock stock = productStockRepository.findByProductCodeForUpdate(productCode)
                .orElseThrow(() -> new ProductStockNotFoundException(productCode));

        if (stock.getAvailableQuantity() < request.quantity()) {
            throw new InsufficientStockException(productCode, request.quantity(), stock.getAvailableQuantity());
        }

        stock.reserve(request.quantity());
        return StockResponse.from(stock);
    }

    @Transactional
    public StockResponse release(String productCode, StockQuantityRequest request) {
        ProductStock stock = productStockRepository.findByProductCodeForUpdate(productCode)
                .orElseThrow(() -> new ProductStockNotFoundException(productCode));

        stock.release(request.quantity());
        return StockResponse.from(stock);
    }

    @Transactional
    public void reserveOrder(List<OrderCreatedItem> items) {
        for (OrderCreatedItem item : items) {
            ProductStock stock = productStockRepository.findByProductCodeForUpdate(item.productCode())
                    .orElseThrow(() -> new ProductStockNotFoundException(item.productCode()));

            if (stock.getAvailableQuantity() < item.quantity()) {
                throw new InsufficientStockException(item.productCode(), item.quantity(), stock.getAvailableQuantity());
            }

            stock.reserve(item.quantity());
        }
    }

    @Transactional
    public boolean reserveOrderFromEvent(UUID eventId, String eventType, List<OrderCreatedItem> items) {
        try {
            processedEventRepository.saveAndFlush(new ProcessedEvent(eventId, eventType));
        } catch (DataIntegrityViolationException exception) {
            return false;
        }

        reserveOrder(items);
        return true;
    }

    @Transactional
    public boolean releaseOrderFromEvent(UUID eventId, String eventType, List<OrderCreatedItem> items) {
        try {
            processedEventRepository.saveAndFlush(new ProcessedEvent(eventId, eventType));
        } catch (DataIntegrityViolationException exception) {
            return false;
        }

        for (OrderCreatedItem item : items) {
            ProductStock stock = productStockRepository.findByProductCodeForUpdate(item.productCode())
                    .orElseThrow(() -> new ProductStockNotFoundException(item.productCode()));
            stock.release(item.quantity());
        }
        return true;
    }
}
