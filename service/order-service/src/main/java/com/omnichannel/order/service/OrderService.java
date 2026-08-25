package com.omnichannel.order.service;

import com.omnichannel.order.dto.CreateOrderRequest;
import com.omnichannel.order.dto.OrderResponse;
import com.omnichannel.order.entity.Order;
import com.omnichannel.order.entity.OrderItem;
import com.omnichannel.order.entity.OrderStatus;
import com.omnichannel.order.event.OrderEventPublisher;
import com.omnichannel.order.exception.InvalidOrderStateException;
import com.omnichannel.order.exception.OrderNotFoundException;
import com.omnichannel.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderEventPublisher orderEventPublisher;

    public OrderService(OrderRepository orderRepository, OrderEventPublisher orderEventPublisher) {
        this.orderRepository = orderRepository;
        this.orderEventPublisher = orderEventPublisher;
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request) {
        Order order = new Order("ORD-" + UUID.randomUUID());
        request.items().forEach(item -> order.addItem(new OrderItem(
                item.productCode(),
                item.quantity(),
                item.unitPrice()
        )));

        OrderResponse response = OrderResponse.from(orderRepository.save(order));
        publishOrderCreatedAfterCommit(response);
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
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse reject(String orderNumber) {
        Order order = findOrder(orderNumber);
        try {
            order.reject();
        } catch (IllegalStateException exception) {
            throw new InvalidOrderStateException(exception.getMessage());
        }
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse cancel(String orderNumber) {
        Order order = findOrder(orderNumber);
        try {
            boolean cancellationRequested = order.requestCancellation();
            OrderResponse response = OrderResponse.from(order);
            if (cancellationRequested) {
                publishOrderCancellationRequestedAfterCommit(response);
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
        return true;
    }

    private Order findOrder(String orderNumber) {
        return orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new OrderNotFoundException(orderNumber));
    }

    private void publishOrderCreatedAfterCommit(OrderResponse response) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                orderEventPublisher.publishOrderCreated(response);
            }
        });
    }

    private void publishOrderCancellationRequestedAfterCommit(OrderResponse response) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                orderEventPublisher.publishOrderCancellationRequested(response);
            }
        });
    }
}
