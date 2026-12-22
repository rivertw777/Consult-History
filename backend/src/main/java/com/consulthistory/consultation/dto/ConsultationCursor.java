package com.consulthistory.consultation.dto;

import com.consulthistory.common.exception.BusinessException;
import com.consulthistory.consultation.domain.Consultation;
import com.consulthistory.consultation.exception.ConsultationExceptionCase;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.OffsetDateTime;
import java.util.Base64;

@Slf4j
public record ConsultationCursor(OffsetDateTime sortedAt, long id) {

    private static final String SEPARATOR = "_";

    public static ConsultationCursor from(Consultation consultation, ConsultationSort sort) {
        OffsetDateTime sortedAt = sort.isByCreatedAt() ? consultation.getCreatedAt() : consultation.getConsultedAt();
        return new ConsultationCursor(sortedAt, consultation.getId());
    }

    public static ConsultationCursor decode(String cursor) {
        try {
            String[] parts = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8)
                    .split(SEPARATOR);
            OffsetDateTime sortedAt = OffsetDateTime.parse(parts[0]);
            // PostgreSQL timestamptz는 OffsetDateTime보다 범위가 좁다
            if (sortedAt.getYear() < 1 || sortedAt.getYear() > 9999) {
                throw new DateTimeException("Out of range");
            }
            return new ConsultationCursor(sortedAt, Long.parseLong(parts[1]));
        } catch (RuntimeException e) {
            log.warn("Failed to decode cursor: {}", e.getClass().getSimpleName());
            throw new BusinessException(ConsultationExceptionCase.INVALID_CURSOR);
        }
    }

    public String encode() {
        String value = sortedAt + SEPARATOR + id;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}
