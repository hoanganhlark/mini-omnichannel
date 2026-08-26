package com.omnichannel.order.repository;

import com.omnichannel.order.document.OrderSearchDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface OrderSearchRepository extends ElasticsearchRepository<OrderSearchDocument, String> {
}
