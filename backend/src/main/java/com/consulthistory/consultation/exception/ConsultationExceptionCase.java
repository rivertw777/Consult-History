package com.consulthistory.consultation.exception;

import com.consulthistory.common.exception.ExceptionCase;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ConsultationExceptionCase implements ExceptionCase {

    DUPLICATE_CONSULTATION(HttpStatus.CONFLICT, "이미 등록된 상담입니다. 목록에서 확인해 주세요.");

    private final HttpStatus status;
    private final String message;
}
