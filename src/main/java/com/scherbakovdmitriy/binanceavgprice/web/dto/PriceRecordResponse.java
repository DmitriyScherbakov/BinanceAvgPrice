package com.scherbakovdmitriy.binanceavgprice.web.dto;

import java.time.Instant;

import com.scherbakovdmitriy.binanceavgprice.domain.PriceRecord;


public record PriceRecordResponse(String symbol, String price, Instant fetchedAt) {

    public static PriceRecordResponse from(PriceRecord record) {
        return new PriceRecordResponse(
                record.getSymbol(),
                record.getPrice().toPlainString(),
                record.getFetchedAt());
    }
}

