package com.scherbakovdmitriy.binanceavgprice.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.scherbakovdmitriy.binanceavgprice.domain.PriceRecord;
import com.scherbakovdmitriy.binanceavgprice.domain.Trend;
import com.scherbakovdmitriy.binanceavgprice.exception.NoPriceDataException;
import com.scherbakovdmitriy.binanceavgprice.service.PriceService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PriceController.class)
@Import(ApiExceptionHandler.class)
class PriceControllerTest {

    private static final Instant FROM = Instant.parse("2026-09-01T00:00:00Z");
    private static final Instant TO = Instant.parse("2026-09-30T23:59:59Z");

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    PriceService priceService;

    @Test
    void latestReturnsNewestRecord() throws Exception {
        PriceRecord record =
                new PriceRecord("BNBUSDT", new BigDecimal("441.68"), Instant.parse("2026-01-01T12:00:00Z"));
        when(priceService.getLatest("BNBUSDT")).thenReturn(record);

        mockMvc.perform(get("/api/v1/prices/latest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbol").value("BNBUSDT"))
                .andExpect(jsonPath("$.price").value("441.68"))
                .andExpect(jsonPath("$.fetchedAt").value("2026-01-01T12:00:00Z"));
    }

    @Test
    void latestNotFoundWhenEmpty() throws Exception {
        when(priceService.getLatest("BNBUSDT")).thenThrow(new NoPriceDataException("??? ??????"));

        mockMvc.perform(get("/api/v1/prices/latest")).andExpect(status().isNotFound());
    }

    @Test
    void averageReturnsComputedValue() throws Exception {
        when(priceService.getAveragePrice(eq("BNBUSDT"), eq(FROM), eq(TO))).thenReturn(new BigDecimal("10.2"));

        mockMvc.perform(get("/api/v1/prices/average").param("from", FROM.toString()).param("to", TO.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averagePrice").value(10.2));
    }

    @Test
    void listReturnsPage() throws Exception {
        PriceRecord row = new PriceRecord("BNBUSDT", new BigDecimal("100"), FROM);
        when(priceService.getPage(eq("BNBUSDT"), eq(FROM), eq(TO), any()))
                .thenReturn(new PageImpl<>(List.of(row), PageRequest.of(0, 20), 135));

        mockMvc.perform(get("/api/v1/prices")
                        .param("from", FROM.toString())
                        .param("to", TO.toString())
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].symbol").value("BNBUSDT"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(135))
                .andExpect(jsonPath("$.hasNext").value(true));
    }

    @Test
    void trendReturnsSnakeCaseDates() throws Exception {
        when(priceService.getTrend(eq("BNBUSDT"), eq(FROM), eq(TO))).thenReturn(Trend.UPWARD);

        mockMvc.perform(get("/api/v1/prices/trend").param("from", FROM.toString()).param("to", TO.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbol").value("BNBUSDT"))
                .andExpect(jsonPath("$.start_date").value("2026-09-01"))
                .andExpect(jsonPath("$.end_date").value("2026-09-30"))
                .andExpect(jsonPath("$.trend").value("UPWARD"));
    }

    @Test
    void badDateFormatReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/prices/average").param("from", "not-a-date").param("to", TO.toString()))
                .andExpect(status().isBadRequest());
    }
}

