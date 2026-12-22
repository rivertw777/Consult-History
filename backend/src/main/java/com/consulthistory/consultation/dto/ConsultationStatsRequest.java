package com.consulthistory.consultation.dto;

public record ConsultationStatsRequest(ConsultationStatsPeriod period) {

    public ConsultationStatsRequest {
        period = period == null ? ConsultationStatsPeriod.TODAY : period;
    }
}
