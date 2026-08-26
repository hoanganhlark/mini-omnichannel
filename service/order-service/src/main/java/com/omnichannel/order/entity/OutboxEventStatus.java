package com.omnichannel.order.entity;

public enum OutboxEventStatus {
    NEW,
    IN_PROGRESS,
    PUBLISHED,
    FAILED,
    PERMANENTLY_FAILED
}
