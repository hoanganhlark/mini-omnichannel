package com.omnichannel.order.service;

import com.omnichannel.order.dto.CreateOrderRequest;
import com.omnichannel.order.dto.OrderResponse;
import com.omnichannel.order.entity.Order;
import com.omnichannel.order.entity.OrderItem;
import com.omnichannel.order.entity.OrderStatus;
import com.omnichannel.common.web.CorrelationIdContext;
import com.omnichannel.order.entity.ProcessedEvent;
import com.omnichannel.order.event.OrderEventPublisher;
import com.omnichannel.order.event.OrderSearchSyncRequestedEvent;
import com.omnichannel.order.exception.InvalidOrderStateException;
import com.omnichannel.order.exception.OrderNotFoundException;
import com.omnichannel.order.repository.OrderRepository;
import com.omnichannel.order.repository.ProcessedEventRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class OrderService {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrderService.class);
    private static final String SERVICE_NAME = "order-service";

    private final OrderRepository orderRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final OrderEventPublisher orderEventPublisher;
    private final StockAvailabilityService stockAvailabilityService;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final Counter ordersCreatedCounter;
    private final Counter ordersConfirmedCounter;
    private final Counter ordersRejectedCounter;

    public OrderService(
            OrderRepository orderRepository,
            ProcessedEventRepository processedEventRepository,
            OrderEventPublisher orderEventPublisher,
            StockAvailabilityService stockAvailabilityService,
            ApplicationEventPublisher applicationEventPublisher,
            MeterRegistry meterRegistry
    ) {
        this.orderRepository = orderRepository;
        this.processedEventRepository = processedEventRepository;
        this.orderEventPublisher = orderEventPublisher;
        this.stockAvailabilityService = stockAvailabilityService;
        this.applicationEventPublisher = applicationEventPublisher;
        this.ordersCreatedCounter = meterRegistry.counter("orders.created");
        this.ordersConfirmedCounter = meterRegistry.counter("orders.confirmed");
        this.ordersRejectedCounter = meterRegistry.counter("orders.rejected");
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request) {
        stockAvailabilityService.assertAvailable(request);

        Order order = new Order("ORD-" + UUID.randomUUID());
        request.items().forEach(item -> order.addItem(new OrderItem(
                item.productCode(),
                item.quantity(),
                item.unitPrice()
        )));

        OrderResponse response = OrderResponse.from(orderRepository.save(order));
        ordersCreatedCounter.increment();
        LOGGER.info(
                "service={} operation=create-order result=created correlationId={} orderNumber={}",
                SERVICE_NAME,
                CorrelationIdContext.getOrCreate(),
                response.orderNumber()
        );
        publishOrderSearchSyncRequested(response.orderNumber());
        orderEventPublisher.publishOrderCreated(response);
        return response;
    }

    @Transactional(readOnly = true)
    public OrderResponse getByOrderNumber(String orderNumber) {
        return orderRepository.findByOrderNumber(orderNumber)
                .map(OrderResponse::from)
                .orElseThrow(() -> new OrderNotFoundException(orderNumber));
    }

    @Transactional
    public OrderResponse confirm(String orderNumber) {
        Order order = findOrder(orderNumber);
        try {
            order.confirm();
        } catch (IllegalStateException exception) {
            throw new InvalidOrderStateException(exception.getMessage());
        }
        ordersConfirmedCounter.increment();
        LOGGER.info(
                "service={} operation=confirm-order result=confirmed correlationId={} orderNumber={}",
                SERVICE_NAME,
                CorrelationIdContext.getOrCreate(),
                orderNumber
        );
        orderEventPublisher.publishOrderConfirmed(orderNumber, CorrelationIdContext.getOrCreate());
        publishOrderSearchSyncRequested(orderNumber);
        return OrderResponse.from(order);
    }

    @Transactional
    public boolean confirmFromEvent(UUID eventId, String eventType, String orderNumber) {
        if (!markEventProcessed(eventId, eventType)) {
            return false;
        }

        confirm(orderNumber);
        return true;
    }

    @Transactional
    public OrderResponse reject(String orderNumber) {
        Order order = findOrder(orderNumber);
        try {
            order.reject();
        } catch (IllegalStateException exception) {
            throw new InvalidOrderStateException(exception.getMessage());
        }
        ordersRejectedCounter.increment();
        LOGGER.info(
                "service={} operation=reject-order result=rejected correlationId={} orderNumber={}",
                SERVICE_NAME,
                CorrelationIdContext.getOrCreate(),
                orderNumber
        );
        orderEventPublisher.publishOrderRejected(orderNumber, CorrelationIdContext.getOrCreate());
        publishOrderSearchSyncRequested(orderNumber);
        return OrderResponse.from(order);
    }

    @Transactional
    public boolean rejectFromEvent(UUID eventId, String eventType, String orderNumber) {
        if (!markEventProcessed(eventId, eventType)) {
            return false;
        }

        reject(orderNumber);
        return true;
    }

    @Transactional
    public OrderResponse cancel(String orderNumber) {
        Order order = findOrder(orderNumber);
        try {
            boolean cancellationRequested = order.requestCancellation();
            OrderResponse response = OrderResponse.from(order);
            if (cancellationRequested) {
                orderEventPublisher.publishOrderCancellationRequested(response);
                publishOrderSearchSyncRequested(orderNumber);
            }
            return response;
        } catch (IllegalStateException exception) {
            throw new InvalidOrderStateException(exception.getMessage());
        }
    }

    @Transactional
    public boolean completeCancellation(String orderNumber) {
        Order order = findOrder(orderNumber);
        if (order.getStatus() == OrderStatus.CANCELLED) {
            return false;
        }

        try {
            order.cancel();
        } catch (IllegalStateException exception) {
            throw new InvalidOrderStateException(exception.getMessage());
        }
        orderEventPublisher.publishOrderCancelled(orderNumber, CorrelationIdContext.getOrCreate());
        publishOrderSearchSyncRequested(orderNumber);
        return true;
    }

    @Transactional
    public boolean completeCancellationFromEvent(UUID eventId, String eventType, String orderNumber) {
        if (!markEventProcessed(eventId, eventType)) {
            return false;
        }

        completeCancellation(orderNumber);
        return true;
    }

    private Order findOrder(String orderNumber) {
        return orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new OrderNotFoundException(orderNumber));
    }

    private boolean markEventProcessed(UUID eventId, String eventType) {
        try {
            processedEventRepository.saveAndFlush(new ProcessedEvent(eventId, eventType));
            return true;
        } catch (DataIntegrityViolationException exception) {
            return false;
        }
    }

    private void publishOrderSearchSyncRequested(String orderNumber) {
        applicationEventPublisher.publishEvent(new OrderSearchSyncRequestedEvent(orderNumber));
    }
}
