package com.scherbakovdmitriy.binanceavgprice.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.scherbakovdmitriy.binanceavgprice.domain.PriceRecord;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


public interface PriceRecordRepository extends JpaRepository<PriceRecord, Long> {

    
    Optional<PriceRecord> findTopBySymbolOrderByFetchedAtDesc(String symbol);

    
    List<PriceRecord> findAllBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc(
            String symbol, Instant from, Instant to);

    
    Page<PriceRecord> findBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc(
            String symbol, Instant from, Instant to, Pageable pageable);

    
    @Query("select avg(p.price) from PriceRecord p "
            + "where p.symbol = :symbol and p.fetchedAt between :from and :to")
    BigDecimal averagePrice(@Param("symbol") String symbol,
                           @Param("from") Instant from,
                           @Param("to") Instant to);
}

