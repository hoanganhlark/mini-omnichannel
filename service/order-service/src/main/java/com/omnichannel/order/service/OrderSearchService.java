package com.omnichannel.order.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.omnichannel.common.web.PageResponse;
import com.omnichannel.order.document.OrderSearchDocument;
import com.omnichannel.order.dto.OrderSearchRequest;
import com.omnichannel.order.dto.OrderSearchResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.StringQuery;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class OrderSearchService {

    private static final String FIELD_ORDER_NUMBER = "orderNumber";
    private static final String FIELD_ORDER_NUMBER_KEYWORD = "orderNumber.keyword";
    private static final String FIELD_STATUS = "status";
    private static final String FIELD_PRODUCT_CODES = "productCodes";
    private static final String FIELD_CREATED_AT = "createdAt";
    private static final String FIELD_TOTAL_AMOUNT = "totalAmount";
    private static final String FIELD_CANCELLATION_REQUESTED = "cancellationRequested";

    private final ElasticsearchOperations elasticsearchOperations;
    private final ObjectMapper objectMapper;

    public OrderSearchService(ElasticsearchOperations elasticsearchOperations, ObjectMapper objectMapper) {
        this.elasticsearchOperations = elasticsearchOperations;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderSearchResponse> search(OrderSearchRequest request) {
        Pageable pageable = PageRequest.of(request.pageOrDefault(), request.sizeOrDefault());
        StringQuery query = new StringQuery(buildQuery(request));
        query.setPageable(pageable);

        SearchHits<OrderSearchDocument> searchHits = elasticsearchOperations.search(query, OrderSearchDocument.class);
        List<OrderSearchResponse> responses = searchHits.stream()
                .map(SearchHit::getContent)
                .map(OrderSearchResponse::from)
                .toList();

        return PageResponse.of(responses, request.pageOrDefault(), request.sizeOrDefault(), searchHits.getTotalHits());
    }

    private String buildQuery(OrderSearchRequest request) {
        ObjectNode query = objectMapper.createObjectNode();
        ArrayNode filters = objectMapper.createArrayNode();

        if (StringUtils.hasText(request.keyword())) {
            filters.add(keywordQuery(request.keyword()));
        }

        if (request.status() != null) {
            filters.add(termQuery(FIELD_STATUS, request.status().name()));
        }

        if (StringUtils.hasText(request.productCode())) {
            filters.add(termQuery(FIELD_PRODUCT_CODES, request.productCode()));
        }

        if (request.cancellationRequested() != null) {
            filters.add(termQuery(FIELD_CANCELLATION_REQUESTED, request.cancellationRequested()));
        }

        ObjectNode createdAtRange = rangeQuery(FIELD_CREATED_AT);
        ObjectNode createdAtRangeValue = rangeValue(createdAtRange, FIELD_CREATED_AT);
        if (request.createdFrom() != null) {
            createdAtRangeValue.put("gte", request.createdFrom().toString());
        }
        if (request.createdTo() != null) {
            createdAtRangeValue.put("lte", request.createdTo().toString());
        }
        addRangeIfPresent(filters, createdAtRange, FIELD_CREATED_AT);

        ObjectNode totalAmountRange = rangeQuery(FIELD_TOTAL_AMOUNT);
        ObjectNode totalAmountRangeValue = rangeValue(totalAmountRange, FIELD_TOTAL_AMOUNT);
        if (request.minTotalAmount() != null) {
            totalAmountRangeValue.put("gte", request.minTotalAmount());
        }
        if (request.maxTotalAmount() != null) {
            totalAmountRangeValue.put("lte", request.maxTotalAmount());
        }
        addRangeIfPresent(filters, totalAmountRange, FIELD_TOTAL_AMOUNT);

        if (filters.isEmpty()) {
            query.set("match_all", objectMapper.createObjectNode());
        } else {
            ObjectNode bool = query.putObject("bool");
            bool.set("filter", filters);
        }

        try {
            return objectMapper.writeValueAsString(query);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to build order search query", exception);
        }
    }

    private ObjectNode wildcardQuery(String field, String value) {
        ObjectNode query = objectMapper.createObjectNode();
        ObjectNode wildcard = query.putObject("wildcard");
        ObjectNode fieldQuery = wildcard.putObject(field);
        fieldQuery.put("value", "*" + value.toLowerCase() + "*");
        fieldQuery.put("case_insensitive", true);
        return query;
    }

    private ObjectNode keywordQuery(String value) {
        ObjectNode query = objectMapper.createObjectNode();
        ObjectNode bool = query.putObject("bool");
        ArrayNode should = bool.putArray("should");
        should.add(wildcardQuery(FIELD_ORDER_NUMBER_KEYWORD, value));
        should.add(wildcardQuery(FIELD_PRODUCT_CODES, value));
        bool.put("minimum_should_match", 1);
        return query;
    }

    private ObjectNode termQuery(String field, String value) {
        ObjectNode query = objectMapper.createObjectNode();
        query.putObject("term").put(field, value);
        return query;
    }

    private ObjectNode termQuery(String field, boolean value) {
        ObjectNode query = objectMapper.createObjectNode();
        query.putObject("term").put(field, value);
        return query;
    }

    private ObjectNode rangeQuery(String field) {
        ObjectNode query = objectMapper.createObjectNode();
        query.putObject("range").putObject(field);
        return query;
    }

    private void addRangeIfPresent(ArrayNode filters, ObjectNode rangeQuery, String field) {
        if (!rangeValue(rangeQuery, field).isEmpty()) {
            filters.add(rangeQuery);
        }
    }

    private ObjectNode rangeValue(ObjectNode rangeQuery, String field) {
        return (ObjectNode) rangeQuery.get("range").get(field);
    }
}
