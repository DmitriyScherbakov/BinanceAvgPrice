package com.scherbakovdmitriy.binanceavgprice.client;

import java.time.Duration;


public class BinanceRateLimitException extends RuntimeException {

    private final Duration retryAfter;

    public BinanceRateLimitException(Duration retryAfter) {
        super("Binance rate limit exceeded (HTTP 429)");
        this.retryAfter = retryAfter;
    }

    
    public Duration retryAfter() {
        return retryAfter;
    }


}

