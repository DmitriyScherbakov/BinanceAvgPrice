package com.scherbakovdmitriy.binanceavgprice.client;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;


class BinanceClientTest {

    private static WireMockServer server;
    private BinanceClient client;

    @BeforeAll
    static void startWireMock() {
        server = new WireMockServer(wireMockConfig().dynamicPort());
        server.start();
    }

    @AfterAll
    static void stopWireMock() {
        server.stop();
    }

    @BeforeEach
    void createClient() {
        RestClient restClient = RestClient.builder()
                .baseUrl(server.baseUrl())
                .build();
        client = new BinanceClient(restClient);
    }

    @Test
    void returnsParsedPrice() {
        server.stubFor(get(urlEqualTo("/api/v3/avgPrice?symbol=BNBUSDT"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"mins\":5,\"price\":\"441.68545531\",\"closeTime\":1796463913227}")));

        AvgPriceResponse response = client.fetchAveragePrice("BNBUSDT");

        assertThat(response.mins()).isEqualTo(5);
        assertThat(response.price()).isEqualTo("441.68545531");
        assertThat(response.closeTime()).isEqualTo(1796463913227L);
    }

    @Test
    void throwsRateLimitExceptionWithRetryAfter() {
        server.stubFor(get(urlEqualTo("/api/v3/avgPrice?symbol=BNBUSDT"))
                .willReturn(aResponse()
                        .withStatus(429)
                        .withHeader("Retry-After", "30")));

        assertThatThrownBy(() -> client.fetchAveragePrice("BNBUSDT"))
                .isInstanceOf(BinanceRateLimitException.class)
                .satisfies(ex -> assertThat(((BinanceRateLimitException) ex).retryAfter())
                        .isEqualTo(Duration.ofSeconds(30)));
    }

    @Test
    void fallsBackWhenRetryAfterIsNotSeconds() {
        server.stubFor(get(urlEqualTo("/api/v3/avgPrice?symbol=BNBUSDT"))
                .willReturn(aResponse()
                        .withStatus(429)
                        .withHeader("Retry-After", "Wed, 21 Oct 2026 07:28:00 GMT")));

        assertThatThrownBy(() -> client.fetchAveragePrice("BNBUSDT"))
                .isInstanceOf(BinanceRateLimitException.class)
                .satisfies(ex -> assertThat(((BinanceRateLimitException) ex).retryAfter())
                        .isEqualTo(Duration.ofSeconds(60)));
    }

    @Test
    void throwsRestClientExceptionOnServerError() {
        server.stubFor(get(urlEqualTo("/api/v3/avgPrice?symbol=BNBUSDT"))
                .willReturn(aResponse().withStatus(500)));

        assertThatThrownBy(() -> client.fetchAveragePrice("BNBUSDT"))
                .isInstanceOf(RestClientException.class)
                .isNotInstanceOf(BinanceRateLimitException.class);
    }

    @Test
    void treatsIpBan418AsRateLimit() {
        server.stubFor(get(urlEqualTo("/api/v3/avgPrice?symbol=BNBUSDT"))
                .willReturn(aResponse()
                        .withStatus(418)
                        .withHeader("Retry-After", "120")));

        assertThatThrownBy(() -> client.fetchAveragePrice("BNBUSDT"))
                .isInstanceOf(BinanceRateLimitException.class)
                .satisfies(ex -> assertThat(((BinanceRateLimitException) ex).retryAfter())
                        .isEqualTo(Duration.ofSeconds(120)));
    }
}

