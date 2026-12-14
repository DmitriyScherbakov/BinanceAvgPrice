package com.scherbakovdmitriy.binanceavgprice.web;

import java.time.Instant;

import com.scherbakovdmitriy.binanceavgprice.service.PriceService;
import com.scherbakovdmitriy.binanceavgprice.web.dto.AveragePriceResponse;
import com.scherbakovdmitriy.binanceavgprice.web.dto.PricePageResponse;
import com.scherbakovdmitriy.binanceavgprice.web.dto.PriceRecordResponse;
import com.scherbakovdmitriy.binanceavgprice.web.dto.TrendResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/v1/prices")
public class PriceController {

    private final PriceService priceService;
    private final String symbol;

    public PriceController(PriceService priceService, @Value("${binance.api.symbol}") String symbol) {
        this.priceService = priceService;
        this.symbol = symbol;
    }

    @GetMapping("/latest")
    public PriceRecordResponse latest() {
        return PriceRecordResponse.from(priceService.getLatest(symbol));
    }

    @GetMapping("/average")
    public AveragePriceResponse average(@RequestParam Instant from, @RequestParam Instant to) {
        return new AveragePriceResponse(priceService.getAveragePrice(symbol, from, to));
    }

    @GetMapping
    public PricePageResponse list(
            @RequestParam Instant from,
            @RequestParam Instant to,
            @PageableDefault(size = 20, sort = "fetchedAt", direction = Sort.Direction.ASC) Pageable pageable) {
        return PricePageResponse.from(priceService.getPage(symbol, from, to, pageable));
    }

    @GetMapping("/trend")
    public TrendResponse trend(@RequestParam Instant from, @RequestParam Instant to) {
        return TrendResponse.of(symbol, from, to, priceService.getTrend(symbol, from, to));
    }
}

