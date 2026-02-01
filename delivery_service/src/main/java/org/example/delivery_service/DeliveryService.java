package org.example.delivery_service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class DeliveryService {

    private static final Logger log = LoggerFactory.getLogger(DeliveryService.class);

    private final DeliveryRepository deliveryRepository;

    public DeliveryService(DeliveryRepository deliveryRepository) {
        this.deliveryRepository = deliveryRepository;
    }

    public Mono<DeliveryResponseDTO> createDelivery(DeliveryRequestDTO request) {
        log.info("Creating delivery for product ID: {}", request.getProductId());

        Delivery delivery = new Delivery(
                request.getProductId(),
                request.getAddress()
        );

        if (request.getRecipientName() != null) {
            delivery.setRecipientName(request.getRecipientName());
        }

        if (request.getPhoneNumber() != null) {
            delivery.setPhoneNumber(request.getPhoneNumber());
        }

        return deliveryRepository.save(delivery)
                .delayElement(Duration.ofMillis(500)) // Имитация обработки
                .doOnNext(saved ->
                        log.info("Delivery created: ID={}, Tracking={}",
                                saved.getId(), saved.getTrackingNumber()))
                .map(this::convertToDTO);
    }


    public Flux<DeliveryResponseDTO> getAllDeliveries() {
        return deliveryRepository.findAll()
                .delayElements(Duration.ofMillis(50))
                .map(this::convertToDTO)
                .doOnSubscribe(subscription ->
                        log.debug("Starting deliveries stream"));
    }

    public Mono<DeliveryResponseDTO> getDeliveryById(Long id) {
        return deliveryRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new RuntimeException("Delivery not found with ID: " + id)
                ))
                .map(this::convertToDTO);
    }

    public Flux<DeliveryResponseDTO> getDeliveriesByProductId(Long productId) {
        return deliveryRepository.findByProductId(productId)
                .map(this::convertToDTO);
    }

    public Mono<DeliveryResponseDTO> getDeliveryByTrackingNumber(String trackingNumber) {
        return deliveryRepository.findByTrackingNumber(trackingNumber)
                .switchIfEmpty(Mono.error(
                        new RuntimeException("Delivery not found with tracking number: " + trackingNumber)
                ))
                .map(this::convertToDTO);
    }

    public Mono<DeliveryResponseDTO> updateDeliveryStatus(Long id, String status) {
        return deliveryRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new RuntimeException("Delivery not found with ID: " + id)
                ))
                .flatMap(delivery -> {
                    delivery.setStatus(status);
                    delivery.setUpdatedAt(LocalDateTime.now());

                    if ("DELIVERED".equals(status)) {
                        delivery.setActualDeliveryDate(java.time.LocalDate.now());
                    }

                    return deliveryRepository.save(delivery);
                })
                .map(this::convertToDTO);
    }

    public Mono<Void> deleteDelivery(Long id) {
        return deliveryRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new RuntimeException("Delivery not found with ID: " + id)
                ))
                .flatMap(deliveryRepository::delete);
    }

    public Flux<DeliveryResponseDTO> getDeliveryStream() {
        return Flux.interval(Duration.ofSeconds(2))
                .flatMap(tick -> deliveryRepository.findAll().take(5))
                .map(this::convertToDTO)
                .doOnSubscribe(subscription ->
                        log.info("Starting delivery SSE stream"));
    }

    public Mono<DeliveryStatistics> getDeliveryStatistics() {
        return deliveryRepository.getDeliveryStatistics()
                .collectList()
                .map(statusCounts -> {
                    DeliveryStatistics stats = new DeliveryStatistics();
                    stats.setGeneratedAt(LocalDateTime.now());

                    for (DeliveryRepository.DeliveryStatusCount count : statusCounts) {
                        switch (count.getStatus()) {
                            case "PENDING" -> stats.setPendingCount(count.getCount());
                            case "SHIPPED" -> stats.setShippedCount(count.getCount());
                            case "DELIVERED" -> stats.setDeliveredCount(count.getCount());
                            case "CANCELLED" -> stats.setCancelledCount(count.getCount());
                        }
                    }

                    long total = stats.getPendingCount() + stats.getShippedCount() +
                            stats.getDeliveredCount() + stats.getCancelledCount();
                    stats.setTotalCount(total);

                    return stats;
                });
    }

    public Flux<DeliveryResponseDTO> searchDeliveriesByAddress(String address) {
        return deliveryRepository.findByAddressContainingIgnoreCase(address)
                .map(this::convertToDTO);
    }

    private DeliveryResponseDTO convertToDTO(Delivery delivery) {
        return DeliveryResponseDTO.builder()
                .id(delivery.getId())
                .productId(delivery.getProductId())
                .address(delivery.getAddress())
                .recipientName(delivery.getRecipientName())
                .phoneNumber(delivery.getPhoneNumber())
                .status(delivery.getStatus())
                .trackingNumber(delivery.getTrackingNumber())
                .estimatedDeliveryDate(delivery.getEstimatedDeliveryDate())
                .actualDeliveryDate(delivery.getActualDeliveryDate())
                .createdAt(delivery.getCreatedAt())
                .updatedAt(delivery.getUpdatedAt())
                .message("Delivery information retrieved successfully")
                .build();
    }

    public static class DeliveryStatistics {
        private LocalDateTime generatedAt;
        private long totalCount;
        private long pendingCount;
        private long shippedCount;
        private long deliveredCount;
        private long cancelledCount;

        public LocalDateTime getGeneratedAt() { return generatedAt; }
        public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }

        public long getTotalCount() { return totalCount; }
        public void setTotalCount(long totalCount) { this.totalCount = totalCount; }

        public long getPendingCount() { return pendingCount; }
        public void setPendingCount(long pendingCount) { this.pendingCount = pendingCount; }

        public long getShippedCount() { return shippedCount; }
        public void setShippedCount(long shippedCount) { this.shippedCount = shippedCount; }

        public long getDeliveredCount() { return deliveredCount; }
        public void setDeliveredCount(long deliveredCount) { this.deliveredCount = deliveredCount; }

        public long getCancelledCount() { return cancelledCount; }
        public void setCancelledCount(long cancelledCount) { this.cancelledCount = cancelledCount; }

        @Override
        public String toString() {
            return "DeliveryStatistics{" +
                    "generatedAt=" + generatedAt +
                    ", totalCount=" + totalCount +
                    ", pendingCount=" + pendingCount +
                    ", shippedCount=" + shippedCount +
                    ", deliveredCount=" + deliveredCount +
                    ", cancelledCount=" + cancelledCount +
                    '}';
        }
    }
}