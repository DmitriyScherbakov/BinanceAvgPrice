package com.scherbakovdmitriy.binanceavgprice.scheduler;

import java.time.Duration;

import com.scherbakovdmitriy.binanceavgprice.client.AvgPriceResponse;
import com.scherbakovdmitriy.binanceavgprice.client.BinanceClient;
import com.scherbakovdmitriy.binanceavgprice.client.BinanceRateLimitException;
import com.scherbakovdmitriy.binanceavgprice.domain.PriceRecord;
import com.scherbakovdmitriy.binanceavgprice.service.PriceService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;


@Component
public class PricePollingScheduler {

    private static final Logger log = LoggerFactory.getLogger(PricePollingScheduler.class);

    private final BinanceClient binanceClient;
    private final PriceService priceService;
    private final String symbol;

    public PricePollingScheduler(
            BinanceClient binanceClient,
            PriceService priceService,
            @Value("${binance.api.symbol}") String symbol) {
        this.binanceClient = binanceClient;
        this.priceService = priceService;
        this.symbol = symbol;
    }

    
    public void poll() {
        try {
            AvgPriceResponse response = binanceClient.fetchAveragePrice(symbol);
            PriceRecord saved = priceService.recordPrice(symbol, response);
            log.info("???? {}: {} (???????? {})", symbol, saved.getPrice(), saved.getFetchedAt());
        } catch (BinanceRateLimitException rateLimit) {
            Duration wait = rateLimit.retryAfter();
            log.warn("????? Binance ??? {}, ????? {} ?, ?????? ?????????", symbol, wait.toSeconds());
            sleep(wait);
        } catch (DataIntegrityViolationException duplicate) {
            log.warn("???????? ?????? {} ? ??? ?? ??????, ??? ????????", symbol);
        } catch (Exception failure) {
            log.error("?????? ?????? Binance ??? {}", symbol, failure);
        }
    }

    
    private static void sleep(Duration duration) {
        if (duration.isZero() || duration.isNegative()) {
            return;
        }
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            log.warn("????? ????? rate limit ????????");
        }
    }
}

