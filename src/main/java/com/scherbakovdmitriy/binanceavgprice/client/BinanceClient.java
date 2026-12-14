package com.scherbakovdmitriy.binanceavgprice.client;

import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;


@Component
public class BinanceClient {

    private final RestClient restClient;

    public BinanceClient(RestClient restClient) {
        this.restClient = restClient;
    }

    
    public AvgPriceResponse fetchAveragePrice(String symbol) {
        return restClient.get()
                .uri("/api/v3/avgPrice?symbol={symbol}", symbol)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                    int code = response.getStatusCode().value();
                    if (code == 429 || code == 418) {
                        throw new BinanceRateLimitException(parseRetryAfter(response.getHeaders().getFirst("Retry-After")));
                    }
                    throw new RestClientException("Binance ?????? ?????? " + response.getStatusCode());
                })
                .body(AvgPriceResponse.class);
    }

    
    private static Duration parseRetryAfter(String header) {
        if (header == null || header.isBlank()) {
            return Duration.ofSeconds(60);
        }
        try {
            long seconds = Long.parseLong(header.trim());
            return seconds > 0 ? Duration.ofSeconds(seconds) : Duration.ofSeconds(60);
        } catch (NumberFormatException e) {
            return Duration.ofSeconds(60);
        }
    }
}

