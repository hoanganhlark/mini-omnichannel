package com.omnichannel.order.runner;

import com.omnichannel.order.service.OrderSearchSyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class OrderSearchReindexRunner implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrderSearchReindexRunner.class);

    private final OrderSearchSyncService orderSearchSyncService;

    public OrderSearchReindexRunner(OrderSearchSyncService orderSearchSyncService) {
        this.orderSearchSyncService = orderSearchSyncService;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            orderSearchSyncService.reindexAll();
        } catch (RuntimeException exception) {
            LOGGER.warn("operation=reindex-order-search result=failed", exception);
        }
    }
}
