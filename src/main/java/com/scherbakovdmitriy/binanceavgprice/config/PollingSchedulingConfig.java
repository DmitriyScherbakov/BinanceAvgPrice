package com.scherbakovdmitriy.binanceavgprice.config;

import java.time.Duration;

import com.scherbakovdmitriy.binanceavgprice.scheduler.PricePollingScheduler;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.IntervalTask;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;


@Configuration
public class PollingSchedulingConfig implements SchedulingConfigurer {

    private final PricePollingScheduler scheduler;
    private final Duration pollInterval;

    public PollingSchedulingConfig(
            PricePollingScheduler scheduler,
            @Value("${app.poll-interval}") Duration pollInterval) {
        this.scheduler = scheduler;
        this.pollInterval = pollInterval;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.addFixedDelayTask(new IntervalTask(scheduler::poll, pollInterval));
    }
}

