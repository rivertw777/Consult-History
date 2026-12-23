package com.consulthistory.summary.domain;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.OffsetDateTime;

@Getter
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class SummaryJob {

    private static final int MAX_ATTEMPTS = 3;
    private static final Duration FIRST_RETRY_DELAY = Duration.ofSeconds(5);
    private static final Duration SECOND_RETRY_DELAY = Duration.ofSeconds(15);

    private Long id;
    private Long consultationId;
    private SummaryJobStatus status;
    private int attempts;
    private OffsetDateTime createdAt;

    // 세 번째 시도 중에 서버가 멈추면 워커가 네 번째로 가져간다
    public boolean isAbandoned() {
        return attempts > MAX_ATTEMPTS;
    }

    public boolean canRetry(SummaryFailureReason reason) {
        return attempts < reason.getMaxAttempts();
    }

    public Duration retryDelay() {
        return attempts == 1 ? FIRST_RETRY_DELAY : SECOND_RETRY_DELAY;
    }
}
