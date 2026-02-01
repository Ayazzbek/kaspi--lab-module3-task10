package org.example.delivery_service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

import static org.springframework.web.reactive.function.server.RequestPredicates.*;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;
import static org.springframework.web.reactive.function.server.ServerResponse.*;

@Configuration
public class DeliveryRouter {

    private static final Logger log = LoggerFactory.getLogger(DeliveryRouter.class);

    @Bean
    public RouterFunction<ServerResponse> deliveryRoutes(DeliveryHandler handler) {
        return route()
                .GET("/deliveries", handler::getAllDeliveries)
                .GET("/deliveries/{id}", handler::getDeliveryById)
                .GET("/deliveries/product/{productId}", handler::getDeliveriesByProductId)
                .GET("/deliveries/tracking/{trackingNumber}", handler::getDeliveryByTrackingNumber)
                .GET("/deliveries/stream", accept(MediaType.TEXT_EVENT_STREAM),
                        handler::getDeliveryStream)
                .GET("/deliveries/statistics", handler::getDeliveryStatistics)
                .GET("/deliveries/search", handler::searchDeliveries)

                .POST("/deliveries", handler::createDelivery)
                .POST("/deliveries/batch", handler::createDeliveriesBatch)

                .PUT("/deliveries/{id}/status", handler::updateDeliveryStatus)

                .DELETE("/deliveries/{id}", handler::deleteDelivery)

                .GET("/health", req -> ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue("""
                            {
                              "status": "UP",
                              "service": "delivery-service-reactive",
                              "timestamp": "%s"
                            }
                            """.formatted(java.time.LocalDateTime.now())))

                .GET("/info", req -> ok()
                        .bodyValue("""
                            Delivery Service (Reactive)
                            ---------------------------
                            • Built with WebFlux
                            • Non-blocking I/O
                            • Reactive PostgreSQL (R2DBC)
                            • Port: 8082
                            """))

                .build();
    }
}