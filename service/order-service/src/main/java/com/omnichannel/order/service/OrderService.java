package com.omnichannel.order.service;

import com.omnichannel.order.dto.CreateOrderRequest;
import com.omnichannel.order.dto.OrderResponse;
import com.omnichannel.order.entity.Order;
import com.omnichannel.order.entity.OrderItem;
import com.omnichannel.order.exception.InvalidOrderStateException;
import com.omnichannel.order.exception.OrderNotFoundException;
import com.omnichannel.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request) {
        Order order = new Order("ORD-" + UUID.randomUUID());
        request.items().forEach(item -> order.addItem(new OrderItem(
                item.productCode(),
                item.quantity(),
                item.unitPrice()
        )));

        return OrderResponse.from(orderRepository.save(order));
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
            order.cancel();
        } catch (IllegalStateException exception) {
            throw new InvalidOrderStateException(exception.getMessage());
        }
        return OrderResponse.from(order);
    }

    private Order findOrder(String orderNumber) {
        return orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new OrderNotFoundException(orderNumber));
    }
}
