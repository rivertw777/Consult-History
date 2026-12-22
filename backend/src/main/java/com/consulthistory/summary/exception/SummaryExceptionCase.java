package com.consulthistory.summary.exception;

import com.consulthistory.common.exception.ExceptionCase;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum SummaryExceptionCase implements ExceptionCase {

    SUMMARY_NOT_FOUND(HttpStatus.NOT_FOUND, "아직 요약이 없습니다."),
    SUMMARY_JOB_NOT_FOUND(HttpStatus.NOT_FOUND, "요약을 요청한 적이 없습니다.");

    private final HttpStatus status;
    private final String message;
}
