package com.omnichannel.stock.entity;

public enum OutboxEventStatus {
    NEW,
    IN_PROGRESS,
    PUBLISHED,
    FAILED
}
