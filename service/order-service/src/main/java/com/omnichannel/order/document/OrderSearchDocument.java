package com.omnichannel.order.document;

import com.omnichannel.order.entity.Order;
import com.omnichannel.order.entity.OrderStatus;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.InnerField;
import org.springframework.data.elasticsearch.annotations.MultiField;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Document(indexName = "orders")
public class OrderSearchDocument {

    protected OrderSearchDocument() {
    }

    public OrderSearchDocument(
            String orderNumber,
            OrderStatus status,
            BigDecimal totalAmount,
            boolean cancellationRequested,
            List<String> productCodes,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.orderNumber = orderNumber;
        this.status = status;
        this.totalAmount = totalAmount;
        this.cancellationRequested = cancellationRequested;
        this.productCodes = List.copyOf(productCodes);
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    @Id
    @MultiField(
            mainField = @Field(type = FieldType.Text),
            otherFields = @InnerField(suffix = "keyword", type = FieldType.Keyword)
    )
    private String orderNumber;

    @Field(type = FieldType.Keyword)
    private OrderStatus status;

    @Field(type = FieldType.Double)
    private BigDecimal totalAmount;

    @Field(type = FieldType.Boolean)
    private boolean cancellationRequested;

    @Field(type = FieldType.Keyword)
    private List<String> productCodes;

    @Field(type = FieldType.Date)
    private Instant createdAt;

    @Field(type = FieldType.Date)
    private Instant updatedAt;

    public static OrderSearchDocument from(Order order) {
        return new OrderSearchDocument(
                order.getOrderNumber(),
                order.getStatus(),
                order.getTotalAmount(),
                order.isCancellationRequested(),
                order.getItems().stream()
                        .map(item -> item.getProductCode())
                        .toList(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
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

    public List<String> getProductCodes() {
        return List.copyOf(productCodes);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
