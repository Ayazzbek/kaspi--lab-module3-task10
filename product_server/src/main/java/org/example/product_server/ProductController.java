package org.example.product_server;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

import static org.springframework.web.reactive.function.server.RequestPredicates.*;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

@Configuration
public class ProductController {

    @Bean
    public RouterFunction<ServerResponse> productRoutes(ProductHandler handler) {
        return route()
                .GET("/products", handler::getAllProducts)
                .GET("/products/{id}", handler::getProductById)
                .GET("/products/search", handler::searchProducts)
                .GET("/products/stream", accept(MediaType.TEXT_EVENT_STREAM),
                        handler::getProductStream)

                .POST("/products", handler::createProduct)

                .PUT("/products/{id}", handler::updateProduct)

                .DELETE("/products/{id}", handler::deleteProduct)

                .GET("/test/reactive", handler::testReactive)
                .GET("/test/health", handler::healthCheck)

                .build();
    }
}

@Component
class ProductHandler {

    private final ProductService productService;

    public ProductHandler(ProductService productService) {
        this.productService = productService;
    }

    public Mono<ServerResponse> getAllProducts(ServerRequest request) {
        return ServerResponse.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(productService.getAllProducts(), Product.class);
    }

    public Mono<ServerResponse> getProductById(ServerRequest request) {
        Long id = Long.parseLong(request.pathVariable("id"));

        return productService.getProductById(id)
                .flatMap(product -> ServerResponse.ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(product))
                .onErrorResume(RuntimeException.class, e ->
                        ServerResponse.status(HttpStatus.NOT_FOUND)
                                .bodyValue(new ErrorResponse(e.getMessage())));
    }

    public Mono<ServerResponse> createProduct(ServerRequest request) {
        return request.bodyToMono(Product.class)
                .flatMap(productService::createProduct)
                .flatMap(product -> ServerResponse.status(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(product))
                .onErrorResume(ServerWebInputException.class, e ->
                        ServerResponse.badRequest()
                                .bodyValue(new ErrorResponse("Invalid product data")))
                .switchIfEmpty(ServerResponse.badRequest()
                        .bodyValue(new ErrorResponse("Request body is empty")));
    }

    public Mono<ServerResponse> updateProduct(ServerRequest request) {
        Long id = Long.parseLong(request.pathVariable("id"));

        return request.bodyToMono(Product.class)
                .flatMap(productDetails -> productService.updateProduct(id, productDetails))
                .flatMap(product -> ServerResponse.ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(product))
                .onErrorResume(RuntimeException.class, e ->
                        ServerResponse.status(HttpStatus.NOT_FOUND)
                                .bodyValue(new ErrorResponse(e.getMessage())));
    }

    public Mono<ServerResponse> deleteProduct(ServerRequest request) {
        Long id = Long.parseLong(request.pathVariable("id"));

        return productService.deleteProduct(id)
                .then(ServerResponse.noContent().build())
                .onErrorResume(RuntimeException.class, e ->
                        ServerResponse.status(HttpStatus.NOT_FOUND)
                                .bodyValue(new ErrorResponse(e.getMessage())));
    }

    public Mono<ServerResponse> searchProducts(ServerRequest request) {
        String name = request.queryParam("name").orElse("");

        return ServerResponse.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(productService.searchProductsByName(name), Product.class);
    }

    public Mono<ServerResponse> getProductStream(ServerRequest request) {
        return ServerResponse.ok()
                .contentType(MediaType.TEXT_EVENT_STREAM)
                .body(productService.getProductStream(), Product.class);
    }

    public Mono<ServerResponse> testReactive(ServerRequest request) {
        return ServerResponse.ok()
                .bodyValue("""
                    Reactive Product Service is running!""");
    }

    public Mono<ServerResponse> healthCheck(ServerRequest request) {
        return ServerResponse.ok()
                .bodyValue("""
                    {
                      "status": "UP",
                      "service": "product-service-reactive",
                      "timestamp": "%s"
                    }
                    """.formatted(java.time.LocalDateTime.now()));
    }

    private static class ErrorResponse {
        private final String message;
        private final long timestamp = System.currentTimeMillis();

        public ErrorResponse(String message) {
            this.message = message;
        }

        public String getMessage() { return message; }
        public long getTimestamp() { return timestamp; }
    }
}