package com.consulthistory.consultation.dto;

import com.consulthistory.consultation.domain.ConsultationStatus;
import com.consulthistory.consultation.domain.ConsultationType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.util.StringUtils;

public record ConsultationSearchRequest(

        String cursor,

        @Min(value = 1, message = SIZE_MESSAGE)
        @Max(value = 100, message = SIZE_MESSAGE)
        Integer size,

        ConsultationType type,

        ConsultationStatus status,

        @Size(max = 50, message = "검색어는 50자 이하로 입력해 주세요.")
        @Pattern(regexp = "[^\\x00]*", message = "사용할 수 없는 문자가 포함되어 있습니다.")
        String customerName,

        ConsultationSort sort
) {

    private static final String SIZE_MESSAGE = "페이지 크기는 1~100이어야 합니다.";

    public ConsultationSearchRequest {
        size = size == null ? 20 : size;
        cursor = StringUtils.hasText(cursor) ? cursor : null;
        customerName = StringUtils.hasText(customerName) ? customerName.strip() : null;
        sort = sort == null ? ConsultationSort.CONSULTED_AT_DESC : sort;
    }
}
