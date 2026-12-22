package com.consulthistory.summary.exception;

import com.consulthistory.summary.domain.SummaryFailureReason;
import lombok.Getter;

import java.time.Duration;

@Getter
public class SummaryFailedException extends RuntimeException {

    private final SummaryFailureReason reason;
    // LLM API가 대기 시간을 알려 주지 않았으면 0이다
    private final Duration retryAfter;

    public SummaryFailedException(SummaryFailureReason reason) {
        this(reason, Duration.ZERO);
    }

    public SummaryFailedException(SummaryFailureReason reason, Duration retryAfter) {
        super("Summary failed: " + reason);
        this.reason = reason;
        this.retryAfter = retryAfter;
    }
}
