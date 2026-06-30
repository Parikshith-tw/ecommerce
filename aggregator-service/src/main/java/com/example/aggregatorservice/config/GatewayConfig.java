package com.example.aggregatorservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class GatewayConfig {

    @Value("${services.product-service.url}")
    private String productServiceUrl;

    @Value("${services.order-service.url}")
    private String orderServiceUrl;

    @Value("${services.cart-service.url}")
    private String cartServiceUrl;

    @Bean
    public RestClient productClient() {
        return RestClient.builder().baseUrl(productServiceUrl).build();
    }

    @Bean
    public RestClient orderClient() {
        return RestClient.builder().baseUrl(orderServiceUrl).build();
    }

    @Bean
    public RestClient cartClient() {
        return RestClient.builder().baseUrl(cartServiceUrl).build();
    }
}
