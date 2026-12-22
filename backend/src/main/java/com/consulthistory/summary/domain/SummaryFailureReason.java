package com.consulthistory.summary.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SummaryFailureReason {

    CONNECTION(3),
    RATE_LIMITED(3),
    PROVIDER_ERROR(3),
    REQUEST_REJECTED(1),
    UNFINISHED_ANSWER(1),
    INVALID_ANSWER(2),
    ABANDONED(1),
    UNEXPECTED(1);

    private final int maxAttempts;
}
