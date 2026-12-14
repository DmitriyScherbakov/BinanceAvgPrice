package com.scherbakovdmitriy.binanceavgprice.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.scherbakovdmitriy.binanceavgprice.domain.PriceRecord;
import com.scherbakovdmitriy.binanceavgprice.domain.Trend;

import org.junit.jupiter.api.Test;

class TrendCalculatorTest {

    private final TrendCalculator calculator = new TrendCalculator();

    private static PriceRecord record(String price, long second) {
        return new PriceRecord("BNBUSDT", new BigDecimal(price),
                Instant.ofEpochSecond(1_800_000_000L + second));
    }

    @Test
    void detectsUpwardTrend() {
        List<PriceRecord> records = List.of(
                record("100", 0), record("110", 60), record("120", 120));

        assertThat(calculator.calculate(records)).isEqualTo(Trend.UPWARD);
    }

    @Test
    void detectsDownwardTrend() {
        List<PriceRecord> records = List.of(
                record("120", 0), record("110", 60), record("100", 120));

        assertThat(calculator.calculate(records)).isEqualTo(Trend.DOWNWARD);
    }

    @Test
    void detectsFlatTrend() {
        List<PriceRecord> records = List.of(
                record("100", 0), record("100.05", 60), record("100", 120));

        assertThat(calculator.calculate(records)).isEqualTo(Trend.FLAT);
    }

    @Test
    void returnsFlatForSinglePoint() {
        assertThat(calculator.calculate(List.of(record("100", 0)))).isEqualTo(Trend.FLAT);
    }

    @Test
    void returnsFlatWhenAllPointsHaveSameTime() {
        List<PriceRecord> records = List.of(
                record("100", 0), record("120", 0), record("140", 0));

        assertThat(calculator.calculate(records)).isEqualTo(Trend.FLAT);
    }

    @Test
    void returnsFlatForEmptyList() {
        assertThat(calculator.calculate(List.of())).isEqualTo(Trend.FLAT);
    }
}

