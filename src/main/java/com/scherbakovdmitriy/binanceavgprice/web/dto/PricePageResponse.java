package com.scherbakovdmitriy.binanceavgprice.web.dto;

import java.util.List;

import com.scherbakovdmitriy.binanceavgprice.domain.PriceRecord;

import org.springframework.data.domain.Page;


public record PricePageResponse(
        List<PriceRecordResponse> items, int page, int size, long totalElements, boolean hasNext) {

    public static PricePageResponse from(Page<PriceRecord> page) {
        List<PriceRecordResponse> items = page.getContent().stream().map(PriceRecordResponse::from).toList();
        return new PricePageResponse(
                items,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.hasNext());
    }
}

