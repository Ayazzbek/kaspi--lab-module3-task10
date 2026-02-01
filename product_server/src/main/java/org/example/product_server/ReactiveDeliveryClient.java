package org.example.product_server;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Component
public class ReactiveDeliveryClient {

    private static final Logger log = LoggerFactory.getLogger(ReactiveDeliveryClient.class);

    private final WebClient webClient;
    private final String deliveryServiceUrl;

    public ReactiveDeliveryClient(
            WebClient.Builder webClientBuilder,
            @Value("${delivery.service.url}") String deliveryServiceUrl) {
        this.deliveryServiceUrl = deliveryServiceUrl;
        this.webClient = webClientBuilder
                .baseUrl(deliveryServiceUrl)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();

        log.info("ReactiveDeliveryClient initialized for URL: {}", deliveryServiceUrl);
    }

    public Mono<DeliveryResponse> createDelivery(DeliveryRequest request) {
        log.info("Sending reactive delivery request for product ID: {}", request.getProductId());

        return webClient.post()
                .uri("/delivery")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(DeliveryResponse.class)
                .timeout(Duration.ofSeconds(5))
                .doOnSubscribe(subscription ->
                        log.debug("Starting delivery request"))
                .doOnSuccess(response ->
                        log.info("Delivery created successfully: {}", response.getStatus()))
                .doOnError(error ->
                        log.error("Delivery service error: {}", error.getMessage()))
                .onErrorResume(WebClientResponseException.class, ex -> {
                    log.warn("Delivery service error {}: {}",
                            ex.getStatusCode(), ex.getStatusText());
                    return Mono.just(new DeliveryResponse(
                            request.getProductId(),
                            "ERROR",
                            "Delivery service unavailable: " + ex.getMessage()
                    ));
                })
                .onErrorResume(ex -> Mono.just(new DeliveryResponse(
                        request.getProductId(),
                        "ERROR",
                        "Failed to create delivery: " + ex.getMessage()
                )));
    }

    public Mono<String> checkDeliveryServiceHealth() {
        return webClient.get()
                .uri("/actuator/health")
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(2))
                .onErrorReturn("{\"status\":\"DOWN\",\"message\":\"Service unavailable\"}");
    }
}