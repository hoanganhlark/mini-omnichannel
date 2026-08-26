package com.omnichannel.stock.service;

import com.omnichannel.stock.dto.CreateStockRequest;
import com.omnichannel.stock.dto.StockAvailabilityFailureReason;
import com.omnichannel.stock.dto.StockAvailabilityItemRequest;
import com.omnichannel.stock.dto.StockAvailabilityItemResponse;
import com.omnichannel.stock.dto.StockAvailabilityRequest;
import com.omnichannel.stock.dto.StockAvailabilityResponse;
import com.omnichannel.stock.dto.StockResponse;
import com.omnichannel.stock.dto.StockQuantityRequest;
import com.omnichannel.common.web.CorrelationIdContext;
import com.omnichannel.stock.entity.ProcessedEvent;
import com.omnichannel.stock.entity.ProductStock;
import com.omnichannel.stock.event.OrderCreatedItem;
import com.omnichannel.stock.event.StockEventPublisher;
import com.omnichannel.stock.event.StockReservationFailureReason;
import com.omnichannel.stock.exception.DuplicateProductCodeException;
import com.omnichannel.stock.exception.InsufficientStockException;
import com.omnichannel.stock.exception.ProductStockNotFoundException;
import com.omnichannel.stock.repository.ProductStockRepository;
import com.omnichannel.stock.repository.ProcessedEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class StockService {

    private static final Logger LOGGER = LoggerFactory.getLogger(StockService.class);
    private static final String SERVICE_NAME = "stock-service";

    private final ProductStockRepository productStockRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final StockCacheService stockCacheService;
    private final StockEventPublisher stockEventPublisher;

    public StockService(
            ProductStockRepository productStockRepository,
            ProcessedEventRepository processedEventRepository,
            StockCacheService stockCacheService,
            StockEventPublisher stockEventPublisher
    ) {
        this.productStockRepository = productStockRepository;
        this.processedEventRepository = processedEventRepository;
        this.stockCacheService = stockCacheService;
        this.stockEventPublisher = stockEventPublisher;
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
            StockResponse response = StockResponse.from(productStockRepository.saveAndFlush(stock));
            LOGGER.info(
                    "service={} operation=create-stock result=created correlationId={} productCode={}",
                    SERVICE_NAME,
                    CorrelationIdContext.getOrCreate(),
                    response.productCode()
            );
            return response;
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateProductCodeException(request.productCode());
        }
    }

    @Transactional(readOnly = true)
    public StockResponse getByProductCode(String productCode) {
        return stockCacheService.get(productCode)
                .orElseGet(() -> findByProductCodeAndCache(productCode));
    }

    private StockResponse findByProductCodeAndCache(String productCode) {
        StockResponse stockResponse = productStockRepository.findByProductCode(productCode)
                .map(StockResponse::from)
                .orElseThrow(() -> new ProductStockNotFoundException(productCode));
        stockCacheService.put(stockResponse);
        return stockResponse;
    }

    @Transactional(readOnly = true)
    public StockAvailabilityResponse checkAvailability(StockAvailabilityRequest request) {
        List<StockAvailabilityItemResponse> items = request.items().stream()
                .map(this::checkItemAvailability)
                .toList();
        boolean available = items.stream().allMatch(StockAvailabilityItemResponse::available);
        return new StockAvailabilityResponse(available, items);
    }

    private StockAvailabilityItemResponse checkItemAvailability(StockAvailabilityItemRequest item) {
        return productStockRepository.findByProductCode(item.productCode())
                .map(stock -> toAvailabilityItemResponse(item, stock))
                .orElseGet(() -> new StockAvailabilityItemResponse(
                        item.productCode(),
                        item.quantity(),
                        0,
                        false,
                        StockAvailabilityFailureReason.PRODUCT_STOCK_NOT_FOUND
                ));
    }

    private StockAvailabilityItemResponse toAvailabilityItemResponse(
            StockAvailabilityItemRequest item,
            ProductStock stock
    ) {
        boolean available = stock.getAvailableQuantity() >= item.quantity();
        StockAvailabilityFailureReason reason = available
                ? null
                : StockAvailabilityFailureReason.INSUFFICIENT_STOCK;
        return new StockAvailabilityItemResponse(
                item.productCode(),
                item.quantity(),
                stock.getAvailableQuantity(),
                available,
                reason
        );
    }

    @Transactional
    public StockResponse reserve(String productCode, StockQuantityRequest request) {
        ProductStock stock = productStockRepository.findByProductCodeForUpdate(productCode)
                .orElseThrow(() -> new ProductStockNotFoundException(productCode));

        if (stock.getAvailableQuantity() < request.quantity()) {
            throw new InsufficientStockException(productCode, request.quantity(), stock.getAvailableQuantity());
        }

        stock.reserve(request.quantity());
        StockResponse stockResponse = StockResponse.from(stock);
        stockCacheService.evict(productCode);
        LOGGER.info(
                "service={} operation=reserve-stock result=reserved correlationId={} productCode={}",
                SERVICE_NAME,
                CorrelationIdContext.getOrCreate(),
                productCode
        );
        return stockResponse;
    }

    @Transactional
    public StockResponse release(String productCode, StockQuantityRequest request) {
        ProductStock stock = productStockRepository.findByProductCodeForUpdate(productCode)
                .orElseThrow(() -> new ProductStockNotFoundException(productCode));

        stock.release(request.quantity());
        StockResponse stockResponse = StockResponse.from(stock);
        stockCacheService.evict(productCode);
        LOGGER.info(
                "service={} operation=release-stock result=released correlationId={} productCode={}",
                SERVICE_NAME,
                CorrelationIdContext.getOrCreate(),
                productCode
        );
        return stockResponse;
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
            stockCacheService.evict(item.productCode());
            LOGGER.info(
                    "service={} operation=reserve-stock result=reserved correlationId={} productCode={}",
                    SERVICE_NAME,
                    CorrelationIdContext.getOrCreate(),
                    item.productCode()
            );
        }
    }

    @Transactional
    public ReserveOrderResult reserveOrderFromEvent(
            UUID eventId,
            String eventType,
            String orderNumber,
            UUID correlationId,
            List<OrderCreatedItem> items
    ) {
        try {
            processedEventRepository.saveAndFlush(new ProcessedEvent(eventId, eventType));
        } catch (DataIntegrityViolationException exception) {
            return ReserveOrderResult.DUPLICATE;
        }

        try {
            reserveOrder(items);
            stockEventPublisher.publishStockReserved(orderNumber, correlationId);
        } catch (InsufficientStockException exception) {
            LOGGER.info(
                    "service={} operation=reserve-stock result=failed correlationId={} orderNumber={} reason={}",
                    SERVICE_NAME,
                    correlationId,
                    orderNumber,
                    StockReservationFailureReason.INSUFFICIENT_STOCK
            );
            stockEventPublisher.publishStockReservationFailed(
                    orderNumber,
                    correlationId,
                    StockReservationFailureReason.INSUFFICIENT_STOCK
            );
            return ReserveOrderResult.FAILED;
        } catch (ProductStockNotFoundException exception) {
            LOGGER.info(
                    "service={} operation=reserve-stock result=failed correlationId={} orderNumber={} reason={}",
                    SERVICE_NAME,
                    correlationId,
                    orderNumber,
                    StockReservationFailureReason.PRODUCT_STOCK_NOT_FOUND
            );
            stockEventPublisher.publishStockReservationFailed(
                    orderNumber,
                    correlationId,
                    StockReservationFailureReason.PRODUCT_STOCK_NOT_FOUND
            );
            return ReserveOrderResult.FAILED;
        }
        return ReserveOrderResult.RESERVED;
    }

    @Transactional
    public boolean releaseOrderFromEvent(
            UUID eventId,
            String eventType,
            String orderNumber,
            UUID correlationId,
            List<OrderCreatedItem> items
    ) {
        try {
            processedEventRepository.saveAndFlush(new ProcessedEvent(eventId, eventType));
        } catch (DataIntegrityViolationException exception) {
            return false;
        }

        for (OrderCreatedItem item : items) {
            ProductStock stock = productStockRepository.findByProductCodeForUpdate(item.productCode())
                    .orElseThrow(() -> new ProductStockNotFoundException(item.productCode()));
            stock.release(item.quantity());
            stockCacheService.evict(item.productCode());
            LOGGER.info(
                    "service={} operation=release-stock result=released correlationId={} productCode={}",
                    SERVICE_NAME,
                    CorrelationIdContext.getOrCreate(),
                    item.productCode()
            );
        }
        stockEventPublisher.publishStockReleased(orderNumber, correlationId);
        return true;
    }
}
