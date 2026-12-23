package com.consulthistory.summary.exception;

import com.consulthistory.summary.domain.SummaryFailureReason;
import lombok.Getter;

@Getter
public class SummaryFailedException extends RuntimeException {

    private final SummaryFailureReason reason;

    public SummaryFailedException(SummaryFailureReason reason) {
        super("Summary failed: " + reason);
        this.reason = reason;
    }
}
