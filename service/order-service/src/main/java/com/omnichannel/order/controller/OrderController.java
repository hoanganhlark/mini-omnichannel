package com.omnichannel.order.controller;

import com.omnichannel.common.web.PageResponse;
import com.omnichannel.order.dto.CreateOrderRequest;
import com.omnichannel.order.dto.OrderResponse;
import com.omnichannel.order.dto.OrderSearchRequest;
import com.omnichannel.order.dto.OrderSearchResponse;
import com.omnichannel.order.service.OrderService;
import com.omnichannel.order.service.OrderSearchService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final OrderSearchService orderSearchService;

    public OrderController(OrderService orderService, OrderSearchService orderSearchService) {
        this.orderService = orderService;
        this.orderSearchService = orderSearchService;
    }

    @PostMapping
    ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request) {
        OrderResponse response = orderService.create(request);
        return ResponseEntity
                .created(URI.create("/api/orders/" + response.orderNumber()))
                .body(response);
    }

    @GetMapping("/search")
    ResponseEntity<PageResponse<OrderSearchResponse>> search(@Valid @ModelAttribute OrderSearchRequest request) {
        return ResponseEntity.ok(orderSearchService.search(request));
    }

    @GetMapping("/{orderNumber}")
    ResponseEntity<OrderResponse> getByOrderNumber(@PathVariable String orderNumber) {
        return ResponseEntity.ok(orderService.getByOrderNumber(orderNumber));
    }

    @PostMapping("/{orderNumber}/confirm")
    ResponseEntity<OrderResponse> confirm(@PathVariable String orderNumber) {
        return ResponseEntity.ok(orderService.confirm(orderNumber));
    }

    @PostMapping("/{orderNumber}/reject")
    ResponseEntity<OrderResponse> reject(@PathVariable String orderNumber) {
        return ResponseEntity.ok(orderService.reject(orderNumber));
    }

    @PostMapping("/{orderNumber}/cancel")
    ResponseEntity<OrderResponse> cancel(@PathVariable String orderNumber) {
        return ResponseEntity.ok(orderService.cancel(orderNumber));
    }
}
