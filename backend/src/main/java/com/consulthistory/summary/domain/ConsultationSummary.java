package com.consulthistory.summary.domain;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Getter
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class ConsultationSummary {

    private Long consultationId;
    private String summary;
    private SummaryCategory category;
    private SummarySentiment sentiment;
    private SummaryProvider provider;
    private String model;
    private OffsetDateTime createdAt;
    private boolean contentChanged;

    public static ConsultationSummary create(Long consultationId, String summary, SummaryCategory category,
                                             SummarySentiment sentiment, SummaryProvider provider,
                                             String model) {
        ConsultationSummary created = new ConsultationSummary();
        created.consultationId = consultationId;
        created.summary = summary;
        created.category = category;
        created.sentiment = sentiment;
        created.provider = provider;
        created.model = model;
        return created;
    }
}
