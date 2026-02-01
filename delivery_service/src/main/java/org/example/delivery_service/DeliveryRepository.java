package org.example.delivery_service;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;

@Repository
public interface DeliveryRepository extends ReactiveCrudRepository<Delivery, Long> {

    Flux<Delivery> findByProductId(Long productId);

    Flux<Delivery> findByStatus(String status);

    Flux<Delivery> findByCreatedAtBetween(LocalDate startDate, LocalDate endDate);

    Mono<Delivery> findByTrackingNumber(String trackingNumber);

    @Query("SELECT * FROM deliveries WHERE status = 'SHIPPED' AND estimated_delivery_date <= CURRENT_DATE")
    Flux<Delivery> findPendingDeliveries();

    @Query("SELECT status, COUNT(*) as count FROM deliveries GROUP BY status")
    Flux<DeliveryStatusCount> getDeliveryStatistics();

    @Query("UPDATE deliveries SET status = :status, updated_at = CURRENT_TIMESTAMP WHERE id = :id")
    Mono<Integer> updateStatus(Long id, String status);

    Flux<Delivery> findByAddressContainingIgnoreCase(String address);

    @Query("SELECT * FROM deliveries WHERE estimated_delivery_date BETWEEN CURRENT_DATE AND CURRENT_DATE + 1")
    Flux<Delivery> findExpiringDeliveries();

    default Mono<Delivery> findByIdOrError(Long id) {
        return findById(id)
                .switchIfEmpty(Mono.error(
                        new RuntimeException("Delivery not found with ID: " + id)
                ));
    }

    interface DeliveryStatusCount {
        String getStatus();
        Long getCount();
    }
}