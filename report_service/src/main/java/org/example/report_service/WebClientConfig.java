package org.example.report_service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

import java.time.Duration;

@Configuration
public class WebClientConfig {

    @Value("${service.product.url}")
    private String productServiceUrl;

    @Value("${service.delivery.url}")
    private String deliveryServiceUrl;

    @Bean
    public WebClient productWebClient() {
        return createWebClient(productServiceUrl, "product-service-client");
    }

    @Bean
    public WebClient deliveryWebClient() {
        return createWebClient(deliveryServiceUrl, "delivery-service-client");
    }

    private WebClient createWebClient(String baseUrl, String clientName) {
        // Настройка пула соединений
        ConnectionProvider provider = ConnectionProvider.builder(clientName)
                .maxConnections(100)
                .maxIdleTime(Duration.ofSeconds(20))
                .maxLifeTime(Duration.ofSeconds(60))
                .pendingAcquireTimeout(Duration.ofSeconds(60))
                .evictInBackground(Duration.ofSeconds(120))
                .build();

        HttpClient httpClient = HttpClient.create(provider)
                .responseTimeout(Duration.ofSeconds(10))
                .compress(true);

        return WebClient.builder()
                .baseUrl(baseUrl)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.USER_AGENT, "Report-Service/1.0")
                .build();
    }
}