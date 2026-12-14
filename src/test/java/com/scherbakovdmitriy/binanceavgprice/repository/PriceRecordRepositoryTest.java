package com.scherbakovdmitriy.binanceavgprice.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.scherbakovdmitriy.binanceavgprice.domain.PriceRecord;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase.Replace;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;


@DataJpaTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
@Testcontainers
class PriceRecordRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired
    PriceRecordRepository repository;

    private static Instant at(String iso) {
        return Instant.parse(iso);
    }

    @Test
    void findsLatestRecord() {
        repository.save(new PriceRecord("BNBUSDT", new BigDecimal("100"), at("2026-01-01T10:00:00Z")));
        repository.save(new PriceRecord("BNBUSDT", new BigDecimal("110"), at("2026-01-01T10:01:00Z")));

        PriceRecord latest = repository.findTopBySymbolOrderByFetchedAtDesc("BNBUSDT").orElseThrow();

        assertThat(latest.getFetchedAt()).isEqualTo(at("2026-01-01T10:01:00Z"));
        assertThat(latest.getPrice()).isEqualByComparingTo("110");
    }

    @Test
    void latestRecordIsScopedToSymbol() {
        repository.save(new PriceRecord("BNBUSDT", new BigDecimal("100"), at("2026-01-01T10:00:00Z")));
        repository.save(new PriceRecord("BTCUSDT", new BigDecimal("50000"), at("2026-01-01T10:05:00Z")));

        PriceRecord latestBnb = repository.findTopBySymbolOrderByFetchedAtDesc("BNBUSDT").orElseThrow();

        assertThat(latestBnb.getSymbol()).isEqualTo("BNBUSDT");
        assertThat(latestBnb.getPrice()).isEqualByComparingTo("100");
    }

    @Test
    void returnsEmptyWhenTableIsEmpty() {
        assertThat(repository.findTopBySymbolOrderByFetchedAtDesc("BNBUSDT")).isEmpty();
    }

    @Test
    void selectsInclusiveRangeInAscendingOrder() {
        repository.save(new PriceRecord("BNBUSDT", new BigDecimal("1"), at("2026-01-01T10:00:00Z")));
        repository.save(new PriceRecord("BNBUSDT", new BigDecimal("2"), at("2026-01-01T10:01:00Z")));
        repository.save(new PriceRecord("BNBUSDT", new BigDecimal("3"), at("2026-01-01T10:02:00Z")));
        repository.save(new PriceRecord("BNBUSDT", new BigDecimal("4"), at("2026-01-01T10:03:00Z")));

        List<PriceRecord> records = repository.findAllBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc(
                "BNBUSDT", at("2026-01-01T10:01:00Z"), at("2026-01-01T10:02:00Z"));

        assertThat(records).hasSize(2);
        assertThat(records.get(0).getPrice()).isEqualByComparingTo("2");
        assertThat(records.get(1).getPrice()).isEqualByComparingTo("3");
    }

    @Test
    void pagesRecordsInStableOrderAndReportsTotal() {
        for (int minute = 0; minute < 5; minute++) {
            repository.save(new PriceRecord("BNBUSDT", BigDecimal.valueOf(minute + 1),
                    at("2026-01-01T10:0" + minute + ":00Z")));
        }

        Page<PriceRecord> firstPage = repository.findBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc(
                "BNBUSDT", at("2026-01-01T10:00:00Z"), at("2026-01-01T10:04:00Z"), PageRequest.of(0, 2));
        Page<PriceRecord> secondPage = repository.findBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc(
                "BNBUSDT", at("2026-01-01T10:00:00Z"), at("2026-01-01T10:04:00Z"), PageRequest.of(1, 2));

        assertThat(firstPage.getTotalElements()).isEqualTo(5);
        assertThat(firstPage.getContent()).extracting(PriceRecord::getPrice)
                .containsExactly(new BigDecimal("1"), new BigDecimal("2"));
        assertThat(secondPage.getContent()).extracting(PriceRecord::getPrice)
                .containsExactly(new BigDecimal("3"), new BigDecimal("4"));
        assertThat(secondPage.hasNext()).isTrue();
    }

    @Test
    void calculatesAverageOnlyForSymbolAndRange() {
        repository.save(new PriceRecord("BNBUSDT", new BigDecimal("100"), at("2026-01-01T10:00:00Z")));
        repository.save(new PriceRecord("BNBUSDT", new BigDecimal("200"), at("2026-01-01T10:01:00Z")));
        repository.save(new PriceRecord("BNBUSDT", new BigDecimal("999"), at("2026-01-01T10:30:00Z")));
        repository.save(new PriceRecord("BTCUSDT", new BigDecimal("50000"), at("2026-01-01T10:01:00Z")));

        BigDecimal average = repository.averagePrice(
                "BNBUSDT", at("2026-01-01T10:00:00Z"), at("2026-01-01T10:01:00Z"));

        assertThat(average).isEqualByComparingTo("150");
    }

    @Test
    void returnsNullAverageWhenNoData() {
        assertThat(repository.averagePrice(
                "BNBUSDT", at("2026-01-01T10:00:00Z"), at("2026-01-01T10:01:00Z"))).isNull();
    }
}

