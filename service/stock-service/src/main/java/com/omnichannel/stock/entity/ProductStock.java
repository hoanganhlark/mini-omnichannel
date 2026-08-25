package com.omnichannel.stock.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

@Entity
@Table(
        name = "product_stock",
        uniqueConstraints = @UniqueConstraint(name = "uk_product_stock_product_code", columnNames = "product_code")
)
@EntityListeners(AuditingEntityListener.class)
public class ProductStock {

    protected ProductStock() {
    }

    public ProductStock(String productCode, String productName, Integer availableQuantity) {
        this.productCode = productCode;
        this.productName = productName;
        this.availableQuantity = availableQuantity;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(name = "product_code", nullable = false, unique = true)
    private String productCode;

    @NotBlank
    @Column(name = "product_name", nullable = false)
    private String productName;

    @NotNull
    @Min(0)
    @Column(name = "available_quantity", nullable = false)
    private Integer availableQuantity;

    @Column(name = "created_at", nullable = false, updatable = false)
    @CreatedDate
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    @LastModifiedDate
    private Instant updatedAt;

    public Long getId() {
        return id;
    }

    public String getProductCode() {
        return productCode;
    }

    public String getProductName() {
        return productName;
    }

    public Integer getAvailableQuantity() {
        return availableQuantity;
    }

    public void reserve(Integer quantity) {
        if (availableQuantity < quantity) {
            throw new IllegalArgumentException("Insufficient stock for product code " + productCode);
        }
        availableQuantity -= quantity;
    }

    public void release(Integer quantity) {
        availableQuantity += quantity;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
