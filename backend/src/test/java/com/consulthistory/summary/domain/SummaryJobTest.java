package com.consulthistory.summary.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class SummaryJobTest {

    @ParameterizedTest
    @CsvSource({"1, 5", "2, 15"})
    @DisplayName("첫 실패는 5초, 두 번째 실패는 15초를 기다린다")
    void decidesRetryDelay(int attempts, long expected) {
        assertThat(job(attempts).retryDelay()).isEqualTo(Duration.ofSeconds(expected));
    }

    @ParameterizedTest
    @CsvSource({"1, CONNECTION, true", "2, RATE_LIMITED, true", "2, PROVIDER_ERROR, true", "3, PROVIDER_ERROR, false",
            "1, REQUEST_REJECTED, false", "1, UNFINISHED_ANSWER, false", "1, INVALID_ANSWER, true", "2, INVALID_ANSWER, false"})
    @DisplayName("일시적인 실패는 세 번, 형식이나 검증에 맞지 않은 답은 두 번까지 시도하고 나머지는 다시 시도하지 않는다")
    void limitsAttemptsByReason(int attempts, SummaryFailureReason reason, boolean expected) {
        assertThat(job(attempts).canRetry(reason)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"3, false", "4, true"})
    @DisplayName("세 번 시도한 작업을 다시 가져왔으면 포기할 작업이다")
    void detectsAbandonedJob(int attempts, boolean expected) {
        assertThat(job(attempts).isAbandoned()).isEqualTo(expected);
    }

    private static SummaryJob job(int attempts) {
        SummaryJob job = BeanUtils.instantiateClass(SummaryJob.class);
        ReflectionTestUtils.setField(job, "attempts", attempts);
        return job;
    }
}
