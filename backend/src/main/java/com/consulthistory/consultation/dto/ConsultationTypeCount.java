package com.consulthistory.consultation.dto;

import com.consulthistory.consultation.domain.ConsultationType;

public record ConsultationTypeCount(ConsultationType type, long count, long todayCount) {
}
