package org.example.report_service;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;


import static org.springframework.web.reactive.function.server.RequestPredicates.*;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;
import static org.springframework.web.reactive.function.server.ServerResponse.*;

@Configuration
public class ReportRouter {

    @Bean
    public RouterFunction<ServerResponse> reportRoutes(ReportHandler handler) {
        return route()
                // Основные endpoint'ы
                .POST("/api/reports/generate", handler::generateReport)
                .POST("/api/reports/generate/parallel", handler::generateReportParallel)
                .POST("/api/reports/generate/with-health-check", handler::generateReportWithHealthCheck)

                // SSE поток
                .GET("/api/reports/stream", accept(MediaType.TEXT_EVENT_STREAM),
                        handler::streamReports)

                // Статистика
                .GET("/api/reports/statistics", handler::getStatistics)

                // Тестовые endpoint'ы
                .GET("/api/reports/test", handler::testEndpoint)
                .GET("/api/reports/test/parallel", handler::testParallel)

                // Health check
                .GET("/health", req -> ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue("""
                            {
                              "status": "UP",
                              "service": "report-service-reactive",
                              "timestamp": "%s",
                              "externalServices": {
                                "productService": "http://localhost:8081",
                                "deliveryService": "http://localhost:8082"
                              }
                            }
                            """.formatted(java.time.LocalDateTime.now())))

                // Информация о сервисе
                .GET("/info", req -> ok()
                        .bodyValue("""
                            📊 Report Service (Reactive)
                            ============================
                            • Port: 8083
                            • Architecture: WebFlux
                            • Non-blocking I/O
                            • Multi-publisher integration
                            • External Services:
                              - Product Service: /products
                              - Delivery Service: /deliveries
                            • Use POST /api/reports/generate
                            """))

                .build();
    }
}