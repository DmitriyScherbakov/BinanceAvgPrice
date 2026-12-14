package com.scherbakovdmitriy.binanceavgprice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.scherbakovdmitriy.binanceavgprice.client.AvgPriceResponse;
import com.scherbakovdmitriy.binanceavgprice.domain.PriceRecord;
import com.scherbakovdmitriy.binanceavgprice.domain.Trend;
import com.scherbakovdmitriy.binanceavgprice.exception.NoPriceDataException;
import com.scherbakovdmitriy.binanceavgprice.repository.PriceRecordRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class PriceServiceTest {

    private static final Instant FROM = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant TO = Instant.parse("2026-01-01T11:00:00Z");

    @Mock
    PriceRecordRepository repository;

    @Mock
    TrendCalculator trendCalculator;

    @InjectMocks
    PriceService service;

    @Test
    void savesParsedPriceWithCurrentTime() {
        when(repository.save(any(PriceRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.recordPrice("BNBUSDT", new AvgPriceResponse(5, "441.68545531", 1796463913227L));

        ArgumentCaptor<PriceRecord> captor = ArgumentCaptor.forClass(PriceRecord.class);
        verify(repository).save(captor.capture());
        PriceRecord saved = captor.getValue();
        assertThat(saved.getSymbol()).isEqualTo("BNBUSDT");
        assertThat(saved.getPrice()).isEqualByComparingTo("441.68545531");
        assertThat(saved.getFetchedAt()).isNotNull();
    }

    @Test
    void latestThrowsWhenNoData() {
        when(repository.findTopBySymbolOrderByFetchedAtDesc("BNBUSDT")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getLatest("BNBUSDT"))
                .isInstanceOf(NoPriceDataException.class);
    }

    @Test
    void averageIsRoundedToPriceScale() {
        when(repository.averagePrice("BNBUSDT", FROM, TO))
                .thenReturn(new BigDecimal("10.123456789012345"));

        BigDecimal average = service.getAveragePrice("BNBUSDT", FROM, TO);

        assertThat(average).isEqualByComparingTo("10.1234567890");
    }

    @Test
    void averageThrowsWhenNoData() {
        when(repository.averagePrice("BNBUSDT", FROM, TO)).thenReturn(null);

        assertThatThrownBy(() -> service.getAveragePrice("BNBUSDT", FROM, TO))
                .isInstanceOf(NoPriceDataException.class);
    }

    @Test
    void pageIsDelegatedToRepository() {
        Page<PriceRecord> page = Page.empty();
        PageRequest sorted = PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "fetchedAt"));
        when(repository.findBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc("BNBUSDT", FROM, TO, sorted))
                .thenReturn(page);

        assertThat(service.getPage("BNBUSDT", FROM, TO, PageRequest.of(0, 20))).isSameAs(page);
    }

    @Test
    void pageIgnoresClientSortAndUsesFetchedAtAsc() {
        Page<PriceRecord> page = Page.empty();
        PageRequest expected = PageRequest.of(1, 5, Sort.by(Sort.Direction.ASC, "fetchedAt"));
        Pageable clientPage = PageRequest.of(1, 5, Sort.by(Sort.Direction.DESC, "price"));
        when(repository.findBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc("BNBUSDT", FROM, TO, expected))
                .thenReturn(page);

        assertThat(service.getPage("BNBUSDT", FROM, TO, clientPage)).isSameAs(page);
    }

    @Test
    void trendIsCalculatedFromRangeRecords() {
        List<PriceRecord> records = List.of(new PriceRecord("BNBUSDT", new BigDecimal("100"), FROM));
        when(repository.findAllBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc("BNBUSDT", FROM, TO))
                .thenReturn(records);
        when(trendCalculator.calculate(records)).thenReturn(Trend.UPWARD);

        assertThat(service.getTrend("BNBUSDT", FROM, TO)).isEqualTo(Trend.UPWARD);
    }

    @Test
    void reversedRangeIsRejected() {
        assertThatThrownBy(() -> service.getPage("BNBUSDT", TO, FROM, PageRequest.of(0, 20)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void nullRangeIsRejected() {
        assertThatThrownBy(() -> service.getAveragePrice("BNBUSDT", null, TO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsMissingPrice() {
        assertThatThrownBy(() -> service.recordPrice("BNBUSDT", new AvgPriceResponse(5, null, 1L)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void trendThrowsWhenRangeHasNoData() {
        when(repository.findAllBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc("BNBUSDT", FROM, TO))
                .thenReturn(List.of());

        assertThatThrownBy(() -> service.getTrend("BNBUSDT", FROM, TO))
                .isInstanceOf(NoPriceDataException.class);
    }
}
