package com.scherbakovdmitriy.binanceavgprice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;


@SpringBootApplication
@EnableScheduling
public class BinanceAvgPriceApplication {

    public static void main(String[] args) {
        SpringApplication.run(BinanceAvgPriceApplication.class, args);
    }
}

