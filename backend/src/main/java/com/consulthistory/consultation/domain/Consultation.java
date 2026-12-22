package com.consulthistory.consultation.domain;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Getter
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class Consultation {

    private Long id;
    private String customerName;
    private String customerPhone;
    private ConsultationType type;
    private String content;
    private ConsultationStatus status;
    private OffsetDateTime consultedAt;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private Integer version;

    public static Consultation create(String customerName, String customerPhone, ConsultationType type,
                                      String content, OffsetDateTime consultedAt, ConsultationStatus status) {
        Consultation consultation = new Consultation();
        consultation.customerName = customerName;
        consultation.customerPhone = customerPhone;
        consultation.type = type;
        consultation.content = content;
        consultation.consultedAt = consultedAt;
        consultation.status = status == null ? ConsultationStatus.RECEIVED : status;
        return consultation;
    }
}
