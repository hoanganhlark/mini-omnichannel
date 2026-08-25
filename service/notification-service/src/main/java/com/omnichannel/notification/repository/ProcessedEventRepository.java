package com.omnichannel.notification.repository;

import com.omnichannel.notification.entity.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {

    @Override
    <S extends ProcessedEvent> S saveAndFlush(S entity);
}
