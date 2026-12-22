package com.consulthistory.summary.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.task.TaskSchedulingAutoConfiguration;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.Mockito.mock;

class SummaryJobWorkerTest {

    @Test
    @DisplayName("네 건을 동시에 처리하고, 종료하면 처리 중인 작업을 끊지 않고 끝낸 뒤 새로 가져오지 않는다")
    void finishesRunningJobsOnShutdown() {
        // given
        SummaryJobService summaryJobService = mock(SummaryJobService.class);
        CountDownLatch running = new CountDownLatch(4);
        AtomicInteger started = new AtomicInteger();
        AtomicInteger finished = new AtomicInteger();
        willAnswer(invocation -> {
            started.incrementAndGet();
            running.countDown();
            Thread.sleep(1_500);
            finished.incrementAndGet();
            return null;
        }).given(summaryJobService).processNext();

        // when
        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withConfiguration(AutoConfigurations.of(TaskSchedulingAutoConfiguration.class))
                .withBean(SummaryJobService.class, () -> summaryJobService)
                .withUserConfiguration(SummaryJobWorker.class)
                .run(context -> assertThat(running.await(5, TimeUnit.SECONDS)).isTrue());

        // then
        assertThat(finished).hasValue(4);
        assertThat(started).hasValue(4);
    }
}
