package com.scherbakovdmitriy.binanceavgprice.scheduler;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import com.scherbakovdmitriy.binanceavgprice.client.AvgPriceResponse;
import com.scherbakovdmitriy.binanceavgprice.client.BinanceClient;
import com.scherbakovdmitriy.binanceavgprice.client.BinanceRateLimitException;
import com.scherbakovdmitriy.binanceavgprice.domain.PriceRecord;
import com.scherbakovdmitriy.binanceavgprice.service.PriceService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClientException;

@ExtendWith(MockitoExtension.class)
class PricePollingSchedulerTest {

    @Mock
    BinanceClient binanceClient;

    @Mock
    PriceService priceService;

    PricePollingScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new PricePollingScheduler(binanceClient, priceService, "BNBUSDT");
    }

    @Test
    void savesPriceOnSuccess() {
        AvgPriceResponse response = new AvgPriceResponse(5, "441.68", 1L);
        PriceRecord saved = new PriceRecord("BNBUSDT", new BigDecimal("441.68"), Instant.parse("2026-01-01T00:00:00Z"));
        when(binanceClient.fetchAveragePrice("BNBUSDT")).thenReturn(response);
        when(priceService.recordPrice("BNBUSDT", response)).thenReturn(saved);

        scheduler.poll();

        verify(priceService).recordPrice("BNBUSDT", response);
    }

    @Test
    void skipsSaveAndWaitsOnRateLimit() {
        when(binanceClient.fetchAveragePrice("BNBUSDT"))
                .thenThrow(new BinanceRateLimitException(Duration.ofMillis(1)));

        scheduler.poll();

        verify(priceService, never()).recordPrice(any(), any());
    }

    @Test
    void continuesAfterNetworkError() {
        when(binanceClient.fetchAveragePrice("BNBUSDT")).thenThrow(new RestClientException("timeout"));

        scheduler.poll();

        verify(priceService, never()).recordPrice(any(), any());
    }
}

