package org.example.product_server;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface ProductRepository extends ReactiveCrudRepository<Product, Long> {

    Flux<Product> findByNameContainingIgnoreCase(String name);

    Flux<Product> findByPriceBetween(Double minPrice, Double maxPrice);

    Flux<Product> findByAddressContainingIgnoreCase(String address);

    @Query("SELECT * FROM products ORDER BY price DESC LIMIT :limit")
    Flux<Product> findTopExpensive(Integer limit);

    @Query("SELECT COUNT(*) FROM products WHERE price > :price")
    Mono<Long> countByPriceGreaterThan(Double price);

    default Mono<Product> findByIdOrError(Long id) {
        return findById(id)
                .switchIfEmpty(Mono.error(
                        new RuntimeException("Product not found with ID: " + id)
                ));
    }
}