package com.omnichannel.order.service;

import com.omnichannel.order.document.OrderSearchDocument;
import com.omnichannel.order.event.OrderSearchSyncRequestedEvent;
import com.omnichannel.order.exception.OrderNotFoundException;
import com.omnichannel.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
public class OrderSearchSyncService {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrderSearchSyncService.class);

    private final OrderRepository orderRepository;
    private final ElasticsearchOperations elasticsearchOperations;

    public OrderSearchSyncService(OrderRepository orderRepository, ElasticsearchOperations elasticsearchOperations) {
        this.orderRepository = orderRepository;
        this.elasticsearchOperations = elasticsearchOperations;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleOrderSearchSyncRequested(OrderSearchSyncRequestedEvent event) {
        try {
            index(event.orderNumber());
        } catch (RuntimeException exception) {
            LOGGER.warn(
                    "operation=sync-order-search result=failed orderNumber={}",
                    event.orderNumber(),
                    exception
            );
        }
    }

    @Transactional(readOnly = true)
    public void index(String orderNumber) {
        OrderSearchDocument document = orderRepository.findByOrderNumber(orderNumber)
                .map(OrderSearchDocument::from)
                .orElseThrow(() -> new OrderNotFoundException(orderNumber));
        elasticsearchOperations.save(document);
    }

    @Transactional(readOnly = true)
    public void reindexAll() {
        orderRepository.findAll().stream()
                .map(OrderSearchDocument::from)
                .forEach(elasticsearchOperations::save);
    }
}
