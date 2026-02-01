package org.example.delivery_service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

import jakarta.validation.Validator;
import java.util.stream.Collectors;

import static org.springframework.web.reactive.function.server.RouterFunctions.route;
import static org.springframework.web.reactive.function.server.ServerResponse.*;

@Component
class DeliveryHandler {

    private static final Logger log = LoggerFactory.getLogger(DeliveryHandler.class);

    private final DeliveryService deliveryService;
    private final Validator validator;

    public DeliveryHandler(DeliveryService deliveryService, Validator validator) {
        this.deliveryService = deliveryService;
        this.validator = validator;
    }

    public Mono<ServerResponse> getAllDeliveries(ServerRequest request) {
        return ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(deliveryService.getAllDeliveries(), DeliveryResponseDTO.class)
                .doOnSubscribe(s ->
                        log.info("GET /deliveries - Retrieving all deliveries"));
    }

    public Mono<ServerResponse> getDeliveryById(ServerRequest request) {
        Long id = Long.parseLong(request.pathVariable("id"));

        return deliveryService.getDeliveryById(id)
                .flatMap(delivery -> ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(delivery))
                .onErrorResume(RuntimeException.class, e ->
                        status(HttpStatus.NOT_FOUND)
                                .bodyValue(createErrorResponse(e.getMessage())))
                .doOnSubscribe(s ->
                        log.info("GET /deliveries/{} - Retrieving delivery", id));
    }

    public Mono<ServerResponse> getDeliveriesByProductId(ServerRequest request) {
        Long productId = Long.parseLong(request.pathVariable("productId"));

        return ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(deliveryService.getDeliveriesByProductId(productId),
                        DeliveryResponseDTO.class)
                .doOnSubscribe(s ->
                        log.info("GET /deliveries/product/{} - Retrieving deliveries", productId));
    }

    public Mono<ServerResponse> getDeliveryByTrackingNumber(ServerRequest request) {
        String trackingNumber = request.pathVariable("trackingNumber");

        return deliveryService.getDeliveryByTrackingNumber(trackingNumber)
                .flatMap(delivery -> ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(delivery))
                .onErrorResume(RuntimeException.class, e ->
                        status(HttpStatus.NOT_FOUND)
                                .bodyValue(createErrorResponse(e.getMessage())))
                .doOnSubscribe(s ->
                        log.info("GET /deliveries/tracking/{} - Retrieving delivery", trackingNumber));
    }

    public Mono<ServerResponse> createDelivery(ServerRequest request) {
        return request.bodyToMono(DeliveryRequestDTO.class)
                .doOnNext(this::validate)
                .flatMap(deliveryService::createDelivery)
                .flatMap(delivery -> status(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(delivery))
                .onErrorResume(ServerWebInputException.class, e ->
                        badRequest().bodyValue(createErrorResponse("Invalid request body")))
                .onErrorResume(ValidationException.class, e ->
                        badRequest().bodyValue(createErrorResponse(e.getMessage())))
                .switchIfEmpty(badRequest()
                        .bodyValue(createErrorResponse("Request body is empty")))
                .doOnSubscribe(s ->
                        log.info("POST /deliveries - Creating new delivery"));
    }

    public Mono<ServerResponse> updateDeliveryStatus(ServerRequest request) {
        Long id = Long.parseLong(request.pathVariable("id"));

        return request.bodyToMono(StatusUpdateRequest.class)
                .flatMap(statusRequest ->
                        deliveryService.updateDeliveryStatus(id, statusRequest.status))
                .flatMap(delivery -> ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(delivery))
                .onErrorResume(RuntimeException.class, e ->
                        status(HttpStatus.NOT_FOUND)
                                .bodyValue(createErrorResponse(e.getMessage())))
                .doOnSubscribe(s ->
                        log.info("PUT /deliveries/{}/status - Updating delivery status", id));
    }

    public Mono<ServerResponse> deleteDelivery(ServerRequest request) {
        Long id = Long.parseLong(request.pathVariable("id"));

        return deliveryService.deleteDelivery(id)
                .then(noContent().build())
                .onErrorResume(RuntimeException.class, e ->
                        status(HttpStatus.NOT_FOUND)
                                .bodyValue(createErrorResponse(e.getMessage())))
                .doOnSubscribe(s ->
                        log.info("DELETE /deliveries/{} - Deleting delivery", id));
    }

    public Mono<ServerResponse> getDeliveryStream(ServerRequest request) {
        return ok()
                .contentType(MediaType.TEXT_EVENT_STREAM)
                .body(deliveryService.getDeliveryStream(), DeliveryResponseDTO.class)
                .doOnSubscribe(s ->
                        log.info("GET /deliveries/stream - Starting SSE stream"));
    }

    public Mono<ServerResponse> getDeliveryStatistics(ServerRequest request) {
        return deliveryService.getDeliveryStatistics()
                .flatMap(stats -> ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(stats))
                .onErrorResume(e -> status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .bodyValue(createErrorResponse("Failed to get statistics")))
                .doOnSubscribe(s ->
                        log.info("GET /deliveries/statistics - Retrieving statistics"));
    }

    public Mono<ServerResponse> searchDeliveries(ServerRequest request) {
        String address = request.queryParam("address").orElse("");

        return ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(deliveryService.searchDeliveriesByAddress(address),
                        DeliveryResponseDTO.class)
                .doOnSubscribe(s ->
                        log.info("GET /deliveries/search?address={} - Searching deliveries", address));
    }

    public Mono<ServerResponse> createDeliveriesBatch(ServerRequest request) {
        return request.bodyToFlux(DeliveryRequestDTO.class)
                .flatMap(dto -> deliveryService.createDelivery(dto))
                .collectList()
                .flatMap(deliveries -> status(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(deliveries))
                .onErrorResume(e -> badRequest()
                        .bodyValue(createErrorResponse("Failed to create deliveries")))
                .doOnSubscribe(s ->
                        log.info("POST /deliveries/batch - Creating batch deliveries"));
    }

    // Валидация DTO
    private void validate(DeliveryRequestDTO dto) {
        var violations = validator.validate(dto);
        if (!violations.isEmpty()) {
            String errorMessage = violations.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .collect(Collectors.joining(", "));
            throw new ValidationException(errorMessage);
        }
    }

    // Создание ответа с ошибкой
    private ErrorResponse createErrorResponse(String message) {
        return new ErrorResponse(message, System.currentTimeMillis());
    }

    // DTO для обновления статуса
    private static class StatusUpdateRequest {
        public String status;
    }

    // Класс для ошибок валидации
    private static class ValidationException extends RuntimeException {
        public ValidationException(String message) {
            super(message);
        }
    }

    // DTO для ошибок
    private static class ErrorResponse {
        private final String message;
        private final long timestamp;
        private final String error = "Delivery Service Error";

        public ErrorResponse(String message, long timestamp) {
            this.message = message;
            this.timestamp = timestamp;
        }

        public String getMessage() { return message; }
        public long getTimestamp() { return timestamp; }
        public String getError() { return error; }
    }
}