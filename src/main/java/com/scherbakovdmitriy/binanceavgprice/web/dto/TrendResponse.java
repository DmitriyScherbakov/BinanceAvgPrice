package com.scherbakovdmitriy.binanceavgprice.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.scherbakovdmitriy.binanceavgprice.domain.Trend;


public record TrendResponse(
        String symbol,
        @JsonProperty("start_date") LocalDate startDate,
        @JsonProperty("end_date") LocalDate endDate,
        Trend trend) {

    public static TrendResponse of(String symbol, Instant from, Instant to, Trend trend) {
        LocalDate start = LocalDate.ofInstant(from, ZoneOffset.UTC);
        LocalDate end = LocalDate.ofInstant(to, ZoneOffset.UTC);
        return new TrendResponse(symbol, start, end, trend);
    }
}

