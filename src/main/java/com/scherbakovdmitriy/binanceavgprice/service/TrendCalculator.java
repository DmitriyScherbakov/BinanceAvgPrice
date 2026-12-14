package com.scherbakovdmitriy.binanceavgprice.service;

import java.util.List;

import com.scherbakovdmitriy.binanceavgprice.domain.PriceRecord;
import com.scherbakovdmitriy.binanceavgprice.domain.Trend;

import org.springframework.stereotype.Component;


@Component
public class TrendCalculator {

    
    private static final double FLAT_THRESHOLD = 0.001;

    
    public Trend calculate(List<PriceRecord> records) {
        if (records.size() < 2) {
            return Trend.FLAT;
        }

        long firstSecond = records.get(0).getFetchedAt().getEpochSecond();
        long lastSecond = records.get(records.size() - 1).getFetchedAt().getEpochSecond();
        long span = lastSecond - firstSecond;
        if (span <= 0) {
            return Trend.FLAT;
        }

        double meanX = 0;
        double meanY = 0;
        for (PriceRecord record : records) {
            meanX += record.getFetchedAt().getEpochSecond() - firstSecond;
            meanY += record.getPrice().doubleValue();
        }
        meanX /= records.size();
        meanY /= records.size();

        double numerator = 0;
        double denominator = 0;
        for (PriceRecord record : records) {
            double x = record.getFetchedAt().getEpochSecond() - firstSecond - meanX;
            double y = record.getPrice().doubleValue() - meanY;
            numerator += x * y;
            denominator += x * x;
        }
        if (denominator == 0) {
            return Trend.FLAT;
        }

        double slopePerSecond = numerator / denominator;
        double changeOverPeriod = slopePerSecond * span;

        double relativeChange = meanY == 0 ? 0 : changeOverPeriod / meanY;
        if (relativeChange > FLAT_THRESHOLD) {
            return Trend.UPWARD;
        }
        if (relativeChange < -FLAT_THRESHOLD) {
            return Trend.DOWNWARD;
        }
        return Trend.FLAT;
    }
}

