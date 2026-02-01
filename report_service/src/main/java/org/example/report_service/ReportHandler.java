package org.example.report_service;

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

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.springframework.web.reactive.function.server.ServerResponse.*;


@Component
class ReportHandler {

    private static final Logger log = LoggerFactory.getLogger(ReportHandler.class);

    private final ReportService reportService;
    private final Validator validator;

    public ReportHandler(ReportService reportService, Validator validator) {
        this.reportService = reportService;
        this.validator = validator;
    }

    public Mono<ServerResponse> generateReport(ServerRequest request) {
        return request.bodyToMono(ReportRequest.class)
                .doOnNext(this::validate)
                .flatMap(reportService::generateReport)
                .flatMap(report -> ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(report))
                .onErrorResume(ServerWebInputException.class, e ->
                        badRequest().bodyValue(createErrorResponse("Invalid request: " + e.getMessage())))
                .onErrorResume(ValidationException.class, e ->
                        badRequest().bodyValue(createErrorResponse("Validation error: " + e.getMessage())))
                .onErrorResume(e -> status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .bodyValue(createErrorResponse("Report generation failed: " + e.getMessage())))
                .switchIfEmpty(badRequest()
                        .bodyValue(createErrorResponse("Request body is empty")))
                .doOnSubscribe(s ->
                        log.info("POST /api/reports/generate - Generating report"));
    }

    public Mono<ServerResponse> generateReportParallel(ServerRequest request) {
        return request.bodyToMono(ReportRequest.class)
                .doOnNext(this::validate)
                .flatMap(reportService::generateReportParallel)
                .flatMap(report -> ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(report))
                .onErrorResume(e -> status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .bodyValue(createErrorResponse("Parallel report generation failed: " + e.getMessage())))
                .doOnSubscribe(s ->
                        log.info("POST /api/reports/generate/parallel - Generating parallel report"));
    }

    public Mono<ServerResponse> generateReportWithHealthCheck(ServerRequest request) {
        return request.bodyToMono(ReportRequest.class)
                .doOnNext(this::validate)
                .flatMap(reportService::generateReportWithHealthCheck)
                .flatMap(report -> ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(report))
                .onErrorResume(e -> status(HttpStatus.SERVICE_UNAVAILABLE)
                        .bodyValue(createErrorResponse("Service unavailable: " + e.getMessage())))
                .doOnSubscribe(s ->
                        log.info("POST /api/reports/generate/with-health-check - Generating report with health check"));
    }

    public Mono<ServerResponse> streamReports(ServerRequest request) {
        String productIdsParam = request.queryParam("productIds").orElse("");
        List<Long> productIds = parseProductIds(productIdsParam);

        if (productIds.isEmpty()) {
            return badRequest().bodyValue(createErrorResponse("productIds parameter is required"));
        }

        return ok()
                .contentType(MediaType.TEXT_EVENT_STREAM)
                .body(reportService.streamReports(productIds), ReportResponse.class)
                .doOnSubscribe(s ->
                        log.info("GET /api/reports/stream - Starting report stream for {} products", productIds.size()));
    }

    public Mono<ServerResponse> getStatistics(ServerRequest request) {
        return reportService.getReportStatistics()
                .flatMap(stats -> ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(stats))
                .onErrorResume(e -> status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .bodyValue(createErrorResponse("Failed to get statistics: " + e.getMessage())))
                .doOnSubscribe(s ->
                        log.info("GET /api/reports/statistics - Getting report statistics"));
    }

    public Mono<ServerResponse> testEndpoint(ServerRequest request) {
        ReportRequest testRequest = new ReportRequest(List.of(1L, 2L, 3L));

        return reportService.generateReport(testRequest)
                .flatMap(report -> ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(report))
                .onErrorResume(e -> ok()
                        .bodyValue(createErrorResponse("Test failed: " + e.getMessage())))
                .doOnSubscribe(s ->
                        log.info("GET /api/reports/test - Test endpoint"));
    }

    public Mono<ServerResponse> testParallel(ServerRequest request) {
        List<Long> testIds = new ArrayList<>();
        for (long i = 1; i <= 50; i++) {
            testIds.add(i);
        }

        ReportRequest testRequest = new ReportRequest(testIds);
        testRequest.setIncludeDetails(true);

        long startTime = System.currentTimeMillis();

        return reportService.generateReportParallel(testRequest)
                .flatMap(report -> {
                    long processingTime = System.currentTimeMillis() - startTime;
                    report.getSummary().setProcessingTime(processingTime + " ms");
                    return ok()
                            .contentType(MediaType.APPLICATION_JSON)
                            .bodyValue(report);
                })
                .onErrorResume(e -> ok()
                        .bodyValue(createErrorResponse("Parallel test failed: " + e.getMessage())))
                .doOnSubscribe(s ->
                        log.info("GET /api/reports/test/parallel - Parallel test with {} IDs", testIds.size()));
    }

    private List<Long> parseProductIds(String productIdsParam) {
        if (productIdsParam == null || productIdsParam.trim().isEmpty()) {
            return List.of();
        }

        try {
            return List.of(productIdsParam.split(","))
                    .stream()
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(Long::parseLong)
                    .toList();
        } catch (NumberFormatException e) {
            return List.of();
        }
    }

    private void validate(ReportRequest request) {
        var violations = validator.validate(request);
        if (!violations.isEmpty()) {
            String errorMessage = violations.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .collect(Collectors.joining(", "));
            throw new ValidationException(errorMessage);
        }
    }

    private ErrorResponse createErrorResponse(String message) {
        return new ErrorResponse(message, System.currentTimeMillis());
    }

    private static class ValidationException extends RuntimeException {
        public ValidationException(String message) {
            super(message);
        }
    }

    private static class ErrorResponse {
        private final String message;
        private final long timestamp;
        private final String error = "Report Service Error";

        public ErrorResponse(String message, long timestamp) {
            this.message = message;
            this.timestamp = timestamp;
        }

        public String getMessage() { return message; }
        public long getTimestamp() { return timestamp; }
        public String getError() { return error; }
    }
}