package org.example.report_service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class ReportService {

    private static final Logger log = LoggerFactory.getLogger(ReportService.class);

    private final ProductClient productClient;
    private final DeliveryClient deliveryClient;

    public ReportService(ProductClient productClient, DeliveryClient deliveryClient) {
        this.productClient = productClient;
        this.deliveryClient = deliveryClient;
    }

    public Mono<ReportResponse> generateReport(ReportRequest request) {
        log.info("Starting report generation for {} product IDs",
                request.getProductIds().size());

        long startTime = System.currentTimeMillis();
        List<Long> productIds = request.getProductIds();

        return Flux.fromIterable(productIds)
                .flatMap(productId -> {
                    Mono<ProductResponse> productMono = productClient.getProductById(productId)
                            .onErrorResume(e -> {
                                log.warn("Failed to fetch product {}: {}", productId, e.getMessage());
                                return Mono.just(createDefaultProduct(productId));
                            });

                    Mono<DeliveryResponse> deliveryMono = deliveryClient.getDeliveryByProductId(productId);

                    return Mono.zip(productMono, deliveryMono)
                            .map(tuple -> createReportItem(tuple.getT1(), tuple.getT2()))
                            .onErrorResume(e -> {
                                log.error("Error processing product {}: {}", productId, e.getMessage());
                                return Mono.just(createErrorReportItem(productId, e.getMessage()));
                            })
                            .subscribeOn(Schedulers.parallel());
                }, 20)
                .collectList()
                .map(reportItems -> {
                    long endTime = System.currentTimeMillis();
                    long processingTime = endTime - startTime;

                    return buildReportResponse(reportItems, processingTime, request.isIncludeDetails());
                })
                .doOnSuccess(report ->
                        log.info("Report generated successfully. ID: {}, Items: {}",
                                report.getReportId(), report.getTotalProducts()))
                .doOnError(error ->
                        log.error("Failed to generate report: {}", error.getMessage()));
    }

    public Mono<ReportResponse> generateReportParallel(ReportRequest request) {
        log.info("Starting parallel report generation for {} product IDs",
                request.getProductIds().size());

        long startTime = System.currentTimeMillis();
        List<Long> productIds = request.getProductIds();

        Flux<ProductResponse> productsFlux = productClient.getProductsByIds(productIds)
                .subscribeOn(Schedulers.parallel());

        Flux<DeliveryResponse> deliveriesFlux = deliveryClient.getDeliveriesByProductIds(productIds)
                .subscribeOn(Schedulers.parallel());

        return Flux.zip(
                        productsFlux.collectMap(ProductResponse::getId, p -> p),
                        deliveriesFlux.collectMap(DeliveryResponse::getProductId, d -> d)
                )
                .flatMap(tuple -> {
                    Map<Long, ProductResponse> productsMap = tuple.getT1();
                    Map<Long, DeliveryResponse> deliveriesMap = tuple.getT2();

                    List<ReportResponse.ReportItem> reportItems = new ArrayList<>();

                    for (Long productId : productIds) {
                        ProductResponse product = productsMap.get(productId);
                        DeliveryResponse delivery = deliveriesMap.get(productId);

                        if (product == null) {
                            product = createDefaultProduct(productId);
                        }

                        if (delivery == null) {
                            delivery = new DeliveryResponse(productId, "NO_DELIVERY");
                        }

                        reportItems.add(createReportItem(product, delivery));
                    }

                    long endTime = System.currentTimeMillis();
                    long processingTime = endTime - startTime;

                    return Mono.just(buildReportResponse(reportItems, processingTime, request.isIncludeDetails()));
                })
                .single()
                .doOnSuccess(report ->
                        log.info("Parallel report generated. ID: {}, Time: {}ms",
                                report.getReportId(), System.currentTimeMillis() - startTime));
    }

    public Mono<ReportResponse> generateReportWithHealthCheck(ReportRequest request) {
        return Mono.zip(
                        productClient.checkHealth(),
                        deliveryClient.checkHealth()
                )
                .flatMap(healthResults -> {
                    boolean productServiceHealthy = healthResults.getT1();
                    boolean deliveryServiceHealthy = healthResults.getT2();

                    if (!productServiceHealthy) {
                        log.error("Product service is unavailable");
                        return Mono.error(new RuntimeException("Product service is unavailable"));
                    }

                    if (!deliveryServiceHealthy) {
                        log.warn("Delivery service is unavailable, using fallback");
                        return generateReportWithDeliveryFallback(request);
                    }

                    return generateReport(request);
                });
    }

    private Mono<ReportResponse> generateReportWithDeliveryFallback(ReportRequest request) {
        log.info("Using fallback for delivery service");

        return productClient.getProductsByIds(request.getProductIds())
                .map(product -> {
                    ReportResponse.ReportItem item = new ReportResponse.ReportItem(
                            product.getId(),
                            product.getName()
                    );
                    item.setProductPrice(product.getPrice());
                    item.setDeliveryStatus("SERVICE_UNAVAILABLE");
                    item.setDeliveryExists(false);
                    item.setErrorMessage("Delivery service is temporarily unavailable");
                    return item;
                })
                .collectList()
                .map(items -> {
                    ReportResponse response = new ReportResponse();
                    response.setTotalProducts(items.size());
                    response.setProductsWithDelivery(0);
                    response.setProductsWithoutDelivery(items.size());
                    response.setReportItems(items);

                    ReportResponse.Summary summary = new ReportResponse.Summary();
                    summary.setTotalItems(items.size());
                    summary.setSuccessfulItems(items.size());
                    summary.setFailedItems(0);
                    summary.setProcessingTime("N/A (fallback mode)");
                    response.setSummary(summary);

                    return response;
                });
    }

    private ReportResponse.ReportItem createReportItem(ProductResponse product, DeliveryResponse delivery) {
        ReportResponse.ReportItem item = new ReportResponse.ReportItem(
                product.getId(),
                product.getName()
        );

        item.setProductPrice(product.getPrice());
        item.setDeliveryExists(!delivery.getStatus().equals("NO_DELIVERY") &&
                !delivery.getStatus().equals("NOT_FOUND"));
        item.setDeliveryStatus(delivery.getStatus());

        if (item.isDeliveryExists()) {
            item.setTrackingNumber(delivery.getTrackingNumber());
            if (delivery.getEstimatedDeliveryDate() != null) {
                item.setEstimatedDelivery(delivery.getEstimatedDeliveryDate().toString());
            }
            if (delivery.getActualDeliveryDate() != null) {
                item.setActualDelivery(delivery.getActualDeliveryDate().toString());
            }
        } else {
            item.setErrorMessage("No delivery information available");
        }

        return item;
    }

    private ReportResponse.ReportItem createErrorReportItem(Long productId, String errorMessage) {
        ReportResponse.ReportItem item = new ReportResponse.ReportItem(productId, "UNKNOWN");
        item.setDeliveryStatus("ERROR");
        item.setDeliveryExists(false);
        item.setErrorMessage(errorMessage);
        return item;
    }

    private ProductResponse createDefaultProduct(Long productId) {
        return new ProductResponse(productId, "Product not found", 0.0, "Unknown");
    }

    private ReportResponse buildReportResponse(List<ReportResponse.ReportItem> items,
                                               long processingTime,
                                               boolean includeDetails) {
        ReportResponse response = new ReportResponse();

        if (!includeDetails) {
            items.forEach(item -> {
                item.setProductPrice(null);
                item.setTrackingNumber(null);
                item.setEstimatedDelivery(null);
                item.setActualDelivery(null);
                item.setErrorMessage(null);
            });
        }

        response.setReportItems(items);
        response.setTotalProducts(items.size());

        AtomicInteger withDelivery = new AtomicInteger();
        AtomicInteger withoutDelivery = new AtomicInteger();

        items.forEach(item -> {
            if (item.isDeliveryExists()) {
                withDelivery.incrementAndGet();
            } else {
                withoutDelivery.incrementAndGet();
            }
        });

        response.setProductsWithDelivery(withDelivery.get());
        response.setProductsWithoutDelivery(withoutDelivery.get());

        ReportResponse.Summary summary = new ReportResponse.Summary();
        summary.setTotalItems(items.size());
        summary.setSuccessfulItems((int) items.stream()
                .filter(item -> item.getErrorMessage() == null)
                .count());
        summary.setFailedItems((int) items.stream()
                .filter(item -> item.getErrorMessage() != null)
                .count());
        summary.setProcessingTime(processingTime + " ms");

        response.setSummary(summary);

        return response;
    }

    public Flux<ReportResponse> streamReports(List<Long> productIds) {
        return Flux.interval(Duration.ofSeconds(10))
                .flatMap(tick -> {
                    ReportRequest request = new ReportRequest(productIds);
                    return generateReport(request);
                })
                .doOnSubscribe(s ->
                        log.info("Starting report streaming"))
                .doOnNext(report ->
                        log.debug("Streamed report: {}", report.getReportId()));
    }

    public Mono<ReportStatistics> getReportStatistics() {
        return Mono.fromCallable(() -> {
            ReportStatistics stats = new ReportStatistics();
            stats.setGeneratedAt(LocalDateTime.now());
            stats.setTotalProcessed(0); // Можно добавить реальную статистику
            stats.setAverageProcessingTime(0);
            return stats;
        });
    }

    public static class ReportStatistics {
        private LocalDateTime generatedAt;
        private long totalProcessed;
        private double averageProcessingTime;

        public LocalDateTime getGeneratedAt() { return generatedAt; }
        public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }

        public long getTotalProcessed() { return totalProcessed; }
        public void setTotalProcessed(long totalProcessed) { this.totalProcessed = totalProcessed; }

        public double getAverageProcessingTime() { return averageProcessingTime; }
        public void setAverageProcessingTime(double averageProcessingTime) { this.averageProcessingTime = averageProcessingTime; }

        @Override
        public String toString() {
            return "ReportStatistics{" +
                    "generatedAt=" + generatedAt +
                    ", totalProcessed=" + totalProcessed +
                    ", averageProcessingTime=" + averageProcessingTime +
                    '}';
        }
    }
}