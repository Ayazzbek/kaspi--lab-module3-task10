package org.example.product_server;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository productRepository;
    private final ReactiveDeliveryClient deliveryClient;

    public ProductService(ProductRepository productRepository,
                          ReactiveDeliveryClient deliveryClient) {
        this.productRepository = productRepository;
        this.deliveryClient = deliveryClient;
    }

    public Mono<Product> createProduct(Product product) {
        log.info("Creating product reactively: {}", product.getName());

        return productRepository.save(product)
                .flatMap(savedProduct -> {
                    DeliveryRequest deliveryRequest = new DeliveryRequest(
                            savedProduct.getId(),
                            savedProduct.getAddress()
                    );

                    return deliveryClient.createDelivery(deliveryRequest)
                            .doOnNext(response ->
                                    log.info("Delivery scheduled: {} - {}",
                                            savedProduct.getId(), response.getStatus()))
                            .thenReturn(savedProduct); // Возвращаем продукт
                })
                .doOnNext(saved ->
                        log.info("Product created: ID {}", saved.getId()))
                .doOnError(error ->
                        log.error("Error creating product: {}", error.getMessage()));
    }

    public Flux<Product> getAllProducts() {
        return productRepository.findAll()
                .delayElements(Duration.ofMillis(10))
                .doOnSubscribe(subscription ->
                        log.debug("Starting products stream"))
                .doOnComplete(() ->
                        log.debug("Products stream completed"));
    }


    public Mono<Product> getProductById(Long id) {
        return productRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new RuntimeException("Product not found with ID: " + id)
                ));
    }


    public Mono<Product> updateProduct(Long id, Product productDetails) {
        return productRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new RuntimeException("Product not found with ID: " + id)
                ))
                .flatMap(existingProduct -> {
                    existingProduct.setName(productDetails.getName());
                    existingProduct.setPrice(productDetails.getPrice());
                    existingProduct.setAddress(productDetails.getAddress());
                    return productRepository.save(existingProduct);
                });
    }

    public Mono<Void> deleteProduct(Long id) {
        return productRepository.findById(id)
                .flatMap(product -> productRepository.delete(product))
                .switchIfEmpty(Mono.error(
                        new RuntimeException("Product not found with ID: " + id)
                ));
    }

    public Flux<Product> searchProductsByName(String name) {
        return productRepository.findByNameContainingIgnoreCase(name);
    }

    public Flux<Product> getProductStream() {
        return Flux.interval(Duration.ofSeconds(1))
                .flatMap(tick -> productRepository.findAll().take(5));
    }
}