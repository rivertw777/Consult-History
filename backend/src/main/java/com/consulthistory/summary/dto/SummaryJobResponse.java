package com.consulthistory.summary.dto;

import com.consulthistory.summary.domain.SummaryJob;
import com.consulthistory.summary.domain.SummaryJobStatus;

import java.time.OffsetDateTime;

public record SummaryJobResponse(
        Long id,
        Long consultationId,
        SummaryJobStatus status,
        OffsetDateTime createdAt
) {

    public static SummaryJobResponse from(SummaryJob job) {
        return new SummaryJobResponse(job.getId(), job.getConsultationId(), job.getStatus(), job.getCreatedAt());
    }
}
