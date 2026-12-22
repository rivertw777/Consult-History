package com.consulthistory.summary.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

import java.time.Duration;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@RequiredArgsConstructor
class SummaryJobWorker implements SchedulingConfigurer {

    private static final Duration POLL_INTERVAL = Duration.ofSeconds(1);

    private final SummaryJobService summaryJobService;

    @Value("${spring.task.scheduling.pool.size}")
    private int workerCount;

    // 한 번에 한 건만 처리해야 서버를 종료할 때 다음 작업을 가져오지 않고 멈춘다
    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        for (int i = 0; i < workerCount; i++) {
            registrar.addFixedDelayTask(summaryJobService::processNext, POLL_INTERVAL);
        }
    }
}
