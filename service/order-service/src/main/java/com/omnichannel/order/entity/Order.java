package com.omnichannel.order.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "orders",
        uniqueConstraints = @UniqueConstraint(name = "uk_orders_order_number", columnNames = "order_number")
)
@EntityListeners(AuditingEntityListener.class)
public class Order {

    protected Order() {
    }

    public Order(String orderNumber) {
        this.orderNumber = orderNumber;
        this.status = OrderStatus.PENDING;
        this.totalAmount = BigDecimal.ZERO;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(name = "order_number", nullable = false, unique = true)
    private String orderNumber;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private OrderStatus status;

    @NotNull
    @PositiveOrZero
    @Column(name = "total_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "cancellation_requested", nullable = false)
    private boolean cancellationRequested;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    @CreatedDate
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    @LastModifiedDate
    private Instant updatedAt;

    public Long getId() {
        return id;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public boolean isCancellationRequested() {
        return cancellationRequested;
    }

    public List<OrderItem> getItems() {
        return List.copyOf(items);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void addItem(OrderItem item) {
        items.add(item);
        item.assignOrder(this);
        totalAmount = totalAmount.add(item.getLineAmount());
    }

    public void confirm() {
        transitionTo(OrderStatus.CONFIRMED);
    }

    public void reject() {
        transitionTo(OrderStatus.REJECTED);
    }

    public void cancel() {
        transitionTo(OrderStatus.CANCELLED);
    }

    public boolean requestCancellation() {
        if (status == OrderStatus.CANCELLED) {
            return false;
        }

        if (status != OrderStatus.CONFIRMED) {
            throw new IllegalStateException("Cannot request cancellation for order " + orderNumber + " with status " + status);
        }

        if (cancellationRequested) {
            return false;
        }

        cancellationRequested = true;
        return true;
    }

    private void transitionTo(OrderStatus nextStatus) {
        boolean allowed = (status == OrderStatus.PENDING && (nextStatus == OrderStatus.CONFIRMED || nextStatus == OrderStatus.REJECTED))
                || (status == OrderStatus.CONFIRMED && nextStatus == OrderStatus.CANCELLED);

        if (!allowed) {
            throw new IllegalStateException("Cannot transition order " + orderNumber + " from " + status + " to " + nextStatus);
        }

        status = nextStatus;
    }
}
