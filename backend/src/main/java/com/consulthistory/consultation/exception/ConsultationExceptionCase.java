package com.consulthistory.consultation.exception;

import com.consulthistory.common.exception.ExceptionCase;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ConsultationExceptionCase implements ExceptionCase {

    INVALID_CURSOR(HttpStatus.BAD_REQUEST, "요청 형식이 올바르지 않습니다."),
    CONSULTATION_NOT_FOUND(HttpStatus.NOT_FOUND, "상담을 찾을 수 없습니다."),
    DUPLICATE_CONSULTATION(HttpStatus.CONFLICT, "이미 등록된 상담입니다. 목록에서 확인해 주세요."),
    DUPLICATE_ON_UPDATE(HttpStatus.CONFLICT, "고객명, 연락처, 상담 유형, 상담 일시가 모두 같은 상담이 이미 있습니다."),
    STALE_CONSULTATION(HttpStatus.CONFLICT, "그사이 수정된 상담입니다. 최신 내용을 확인한 뒤 다시 수정해 주세요.");

    private final HttpStatus status;
    private final String message;
}
