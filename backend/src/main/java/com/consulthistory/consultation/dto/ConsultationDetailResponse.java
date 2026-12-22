package com.consulthistory.consultation.dto;

import com.consulthistory.consultation.domain.Consultation;
import com.consulthistory.consultation.domain.ConsultationStatus;
import com.consulthistory.consultation.domain.ConsultationType;

import java.time.OffsetDateTime;

public record ConsultationDetailResponse(
        Long id,
        String customerName,
        String customerPhone,
        ConsultationType type,
        String content,
        OffsetDateTime consultedAt,
        ConsultationStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        Integer version
) {

    public static ConsultationDetailResponse from(Consultation consultation) {
        return new ConsultationDetailResponse(
                consultation.getId(),
                consultation.getCustomerName(),
                consultation.getCustomerPhone(),
                consultation.getType(),
                consultation.getContent(),
                consultation.getConsultedAt(),
                consultation.getStatus(),
                consultation.getCreatedAt(),
                consultation.getUpdatedAt(),
                consultation.getVersion());
    }
}
