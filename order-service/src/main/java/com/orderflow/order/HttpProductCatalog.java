package com.orderflow.order;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class HttpProductCatalog implements ProductCatalog {

    private final RestClient client;

    public HttpProductCatalog(@Value("${inventory.url}") String inventoryUrl) {
        // Short timeouts, so a slow inventory service can't freeze this one.
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(2));
        this.client = RestClient.builder().baseUrl(inventoryUrl).requestFactory(factory).build();
    }

    @Override
    public Optional<Product> findById(Long productId) {
        try {
            return Optional.ofNullable(client.get()
                    .uri("/api/products/{id}", productId)
                    .retrieve()
                    .body(Product.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Products are unavailable right now, please try again", e);
        }
    }
}
