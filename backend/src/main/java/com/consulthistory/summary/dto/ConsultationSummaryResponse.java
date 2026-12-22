package com.consulthistory.summary.dto;

import com.consulthistory.summary.domain.ConsultationSummary;
import com.consulthistory.summary.domain.SummaryCategory;
import com.consulthistory.summary.domain.SummarySentiment;

import java.time.OffsetDateTime;

public record ConsultationSummaryResponse(
        Long consultationId,
        String summary,
        SummaryCategory category,
        SummarySentiment sentiment,
        String model,
        OffsetDateTime createdAt,
        boolean contentChanged
) {

    public static ConsultationSummaryResponse from(ConsultationSummary summary) {
        return new ConsultationSummaryResponse(
                summary.getConsultationId(),
                summary.getSummary(),
                summary.getCategory(),
                summary.getSentiment(),
                summary.getModel(),
                summary.getCreatedAt(),
                summary.isContentChanged());
    }
}
