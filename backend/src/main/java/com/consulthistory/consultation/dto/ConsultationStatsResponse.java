package com.consulthistory.consultation.dto;

import com.consulthistory.consultation.domain.ConsultationType;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public record ConsultationStatsResponse(long todayCount, Map<ConsultationType, Long> typeCounts) {

    public static ConsultationStatsResponse from(List<ConsultationTypeCount> counts) {
        long todayCount = 0;
        Map<ConsultationType, Long> typeCounts = new EnumMap<>(ConsultationType.class);
        for (ConsultationType type : ConsultationType.values()) {
            typeCounts.put(type, 0L);
        }
        for (ConsultationTypeCount count : counts) {
            todayCount += count.todayCount();
            typeCounts.put(count.type(), count.count());
        }
        return new ConsultationStatsResponse(todayCount, typeCounts);
    }
}
