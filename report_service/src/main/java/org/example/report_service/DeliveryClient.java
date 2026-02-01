package org.example.report_service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class DeliveryClient {

    private static final Logger log = LoggerFactory.getLogger(DeliveryClient.class);

    private final WebClient webClient;

    private final Map<Long, DeliveryResponse> deliveryCache = new ConcurrentHashMap<>();

    public DeliveryClient(@Qualifier("deliveryWebClient") WebClient webClient) {
        this.webClient = webClient;
    }

    public Mono<DeliveryResponse> getDeliveryByProductId(Long productId) {
        log.debug("Fetching delivery for product ID: {}", productId);

        // Проверка кэша (опционально)
        DeliveryResponse cached = deliveryCache.get(productId);
        if (cached != null) {
            log.debug("Delivery from cache for product ID: {}", productId);
            return Mono.just(cached);
        }

        return webClient.get()
                .uri("/deliveries/product/{productId}", productId)
                .retrieve()
                .bodyToFlux(DeliveryResponse.class)
                .next() // Берем первую доставку (предполагаем одна доставка на продукт)
                .timeout(Duration.ofSeconds(5))
                .doOnSuccess(delivery -> {
                    log.debug("Successfully fetched delivery for product: {}", productId);
                    deliveryCache.put(productId, delivery); // Кэшируем
                })
                .doOnError(error ->
                        log.error("Error fetching delivery for product {}: {}",
                                productId, error.getMessage()))
                .onErrorResume(WebClientResponseException.NotFound.class, e -> {
                    log.debug("No delivery found for product: {}", productId);
                    return Mono.just(new DeliveryResponse(productId, "NOT_FOUND"));
                })
                .onErrorResume(WebClientResponseException.class, e -> {
                    log.error("Delivery service error for product {}: {} - {}",
                            productId, e.getStatusCode(), e.getStatusText());
                    return Mono.just(new DeliveryResponse(productId, "SERVICE_ERROR"));
                })
                .onErrorResume(e -> {
                    log.error("Unexpected error fetching delivery for product {}: {}",
                            productId, e.getMessage());
                    return Mono.just(new DeliveryResponse(productId, "UNKNOWN_ERROR"));
                })
                .defaultIfEmpty(new DeliveryResponse(productId, "NO_DELIVERY"));
    }

    public Flux<DeliveryResponse> getDeliveriesByProductIds(List<Long> productIds) {
        log.info("Fetching deliveries for {} products", productIds.size());

        return Flux.fromIterable(productIds)
                .flatMap(this::getDeliveryByProductId, 10) // 10 параллельных запросов
                .doOnSubscribe(s ->
                        log.debug("Starting batch delivery fetch"))
                .doOnComplete(() ->
                        log.info("Batch delivery fetch completed"));
    }


    public Flux<DeliveryResponse> getAllDeliveries() {
        return webClient.get()
                .uri("/deliveries")
                .retrieve()
                .bodyToFlux(DeliveryResponse.class)
                .timeout(Duration.ofSeconds(10))
                .doOnSubscribe(s ->
                        log.debug("Fetching all deliveries"))
                .doOnComplete(() ->
                        log.debug("All deliveries fetched"));
    }

    public Mono<Boolean> checkHealth() {
        return webClient.get()
                .uri("/health")
                .retrieve()
                .bodyToMono(String.class)
                .map(response -> response.contains("\"status\":\"UP\""))
                .timeout(Duration.ofSeconds(3))
                .onErrorReturn(false)
                .doOnSuccess(healthy ->
                        log.info("Delivery service health check: {}",
                                healthy ? "HEALTHY" : "UNHEALTHY"));
    }


    public void clearCache() {
        deliveryCache.clear();
        log.info("Delivery cache cleared");
    }
}