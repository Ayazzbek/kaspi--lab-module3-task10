package org.example.report_service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

@Service
public class ProductClient {

    private static final Logger log = LoggerFactory.getLogger(ProductClient.class);

    private final WebClient webClient;

    public ProductClient(@Qualifier("productWebClient") WebClient webClient) {
        this.webClient = webClient;
    }


    public Mono<ProductResponse> getProductById(Long productId) {
        log.debug("Fetching product by ID: {}", productId);

        return webClient.get()
                .uri("/products/{id}", productId)
                .retrieve()
                .bodyToMono(ProductResponse.class)
                .timeout(Duration.ofSeconds(5))
                .doOnSuccess(product ->
                        log.debug("Successfully fetched product: {}", productId))
                .doOnError(error ->
                        log.error("Error fetching product {}: {}", productId, error.getMessage()))
                .onErrorResume(WebClientResponseException.NotFound.class, e -> {
                    log.warn("Product not found: {}", productId);
                    return Mono.empty(); // Возвращаем пустой Mono, если продукт не найден
                })
                .onErrorResume(WebClientResponseException.class, e -> {
                    log.error("Product service error for {}: {} - {}",
                            productId, e.getStatusCode(), e.getStatusText());
                    return Mono.error(new RuntimeException(
                            String.format("Product service error for ID %s: %s",
                                    productId, e.getStatusCode())));
                })
                .onErrorResume(e -> {
                    log.error("Unexpected error fetching product {}: {}",
                            productId, e.getMessage());
                    return Mono.empty(); // Возвращаем пустой Mono при других ошибках
                });
    }


    public Flux<ProductResponse> getProductsByIds(List<Long> productIds) {
        log.info("Fetching {} products in batch", productIds.size());

        // Параллельное выполнение запросов
        return Flux.fromIterable(productIds)
                .flatMap(this::getProductById, 10) // Максимум 10 параллельных запросов
                .doOnSubscribe(s ->
                        log.debug("Starting batch product fetch"))
                .doOnComplete(() ->
                        log.info("Batch product fetch completed"));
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
                        log.info("Product service health check: {}",
                                healthy ? "HEALTHY" : "UNHEALTHY"));
    }

    public Flux<ProductResponse> getAllProducts() {
        return webClient.get()
                .uri("/products")
                .retrieve()
                .bodyToFlux(ProductResponse.class)
                .timeout(Duration.ofSeconds(10))
                .doOnSubscribe(s ->
                        log.debug("Fetching all products"))
                .doOnComplete(() ->
                        log.debug("All products fetched"));
    }
}