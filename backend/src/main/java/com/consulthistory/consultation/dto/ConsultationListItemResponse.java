package com.consulthistory.consultation.dto;

import com.consulthistory.consultation.domain.Consultation;
import com.consulthistory.consultation.domain.ConsultationStatus;
import com.consulthistory.consultation.domain.ConsultationType;

import java.time.OffsetDateTime;

public record ConsultationListItemResponse(
        Long id,
        String customerName,
        String customerPhone,
        ConsultationType type,
        OffsetDateTime consultedAt,
        ConsultationStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {

    public static ConsultationListItemResponse from(Consultation consultation) {
        return new ConsultationListItemResponse(
                consultation.getId(),
                consultation.getCustomerName(),
                consultation.getCustomerPhone(),
                consultation.getType(),
                consultation.getConsultedAt(),
                consultation.getStatus(),
                consultation.getCreatedAt(),
                consultation.getUpdatedAt());
    }
}
