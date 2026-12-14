package com.scherbakovdmitriy.binanceavgprice.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

import com.scherbakovdmitriy.binanceavgprice.client.AvgPriceResponse;
import com.scherbakovdmitriy.binanceavgprice.domain.PriceRecord;
import com.scherbakovdmitriy.binanceavgprice.domain.Trend;
import com.scherbakovdmitriy.binanceavgprice.exception.NoPriceDataException;
import com.scherbakovdmitriy.binanceavgprice.repository.PriceRecordRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PriceService {

    private static final int PRICE_SCALE = 10;

    private final PriceRecordRepository repository;
    private final TrendCalculator trendCalculator;

    public PriceService(PriceRecordRepository repository, TrendCalculator trendCalculator) {
        this.repository = repository;
        this.trendCalculator = trendCalculator;
    }

    @Transactional
    public PriceRecord recordPrice(String symbol, AvgPriceResponse response) {
        if (response == null || response.price() == null || response.price().isBlank()) {
            throw new IllegalStateException("Binance ?????? ?????? ????");
        }
        BigDecimal price = new BigDecimal(response.price());
        return repository.save(new PriceRecord(symbol, price, Instant.now()));
    }

    @Transactional(readOnly = true)
    public PriceRecord getLatest(String symbol) {
        return repository.findTopBySymbolOrderByFetchedAtDesc(symbol)
                .orElseThrow(() -> new NoPriceDataException("??? ?????? ?? ???? " + symbol));
    }

    @Transactional(readOnly = true)
    public BigDecimal getAveragePrice(String symbol, Instant from, Instant to) {
        validateRange(from, to);
        BigDecimal average = repository.averagePrice(symbol, from, to);
        if (average == null) {
            throw new NoPriceDataException("??? ?????? ?? ?????? " + from + " .. " + to);
        }
        return average.setScale(PRICE_SCALE, RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public Page<PriceRecord> getPage(String symbol, Instant from, Instant to, Pageable pageable) {
        validateRange(from, to);
        Pageable sorted = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                Sort.by(Sort.Direction.ASC, "fetchedAt"));
        return repository.findBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc(symbol, from, to, sorted);
    }

    @Transactional(readOnly = true)
    public Trend getTrend(String symbol, Instant from, Instant to) {
        validateRange(from, to);
        List<PriceRecord> records =
                repository.findAllBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc(symbol, from, to);
        if (records.isEmpty()) {
            throw new NoPriceDataException("??? ?????? ?? ?????? " + from + " .. " + to);
        }
        return trendCalculator.calculate(records);
    }

    private static void validateRange(Instant from, Instant to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("from ? to ???????????");
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("from ?????? ???? ?? ????? to");
        }
    }
}
