package com.consulthistory.consultation.dto;

import com.consulthistory.consultation.domain.ConsultationStatus;
import com.consulthistory.consultation.domain.ConsultationType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;

public record ConsultationCreateRequest(

        @NotBlank(message = "고객명을 입력해 주세요.")
        @Size(max = 50, message = "고객명은 50자 이하로 입력해 주세요.")
        @Pattern(regexp = STORABLE, message = STORABLE_MESSAGE)
        @Schema(example = "김민수")
        String customerName,

        @NotBlank(message = "연락처를 입력해 주세요.")
        @Pattern(regexp = "[0-9]{8,15}", message = "연락처는 숫자 8~15자리로 입력해 주세요.")
        @Schema(example = "010-1234-5678")
        String customerPhone,

        @NotNull(message = "상담 유형을 선택해 주세요.")
        ConsultationType type,

        @NotBlank(message = "상담 내용을 입력해 주세요.")
        @Size(max = 10_000, message = "상담 내용은 10,000자 이하로 입력해 주세요.")
        @Pattern(regexp = STORABLE, message = STORABLE_MESSAGE)
        @Schema(example = "이번 달 요금이 평소보다 많이 청구되었다고 문의함.")
        String content,

        @NotNull(message = "상담 일시를 입력해 주세요.")
        @PastOrPresent(message = "상담 일시는 현재보다 늦을 수 없습니다.")
        @NotBefore(value = "2000-01-01T00:00:00+09:00", message = "상담 일시는 2000년 1월 1일 이후로 입력해 주세요.")
        @Schema(example = "2026-12-22T10:30:00+09:00")
        OffsetDateTime consultedAt,

        ConsultationStatus status
) {

    // PostgreSQL은 NUL을 저장하지 못하고, 짝 없는 서로게이트는 ?로 바뀌어 저장된다
    private static final String STORABLE = "[^\\x00\\p{Cs}]*";
    private static final String STORABLE_MESSAGE = "사용할 수 없는 문자가 포함되어 있습니다.";

    // 검증보다 먼저 실행되어 위 제약은 변환한 값을 검사한다
    public ConsultationCreateRequest {
        customerName = customerName == null ? null : replaceNbsp(customerName).strip();
        customerPhone = customerPhone == null ? null : customerPhone.replace("-", "");
        content = content == null ? null : replaceNbsp(content);
        consultedAt = consultedAt == null ? null : consultedAt.truncatedTo(ChronoUnit.MINUTES);
    }

    // strip()과 @NotBlank는 NBSP를 공백으로 보지 않는다
    private static String replaceNbsp(String value) {
        return value.replace('\u00a0', ' ');
    }
}
