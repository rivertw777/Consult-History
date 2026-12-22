package com.consulthistory.consultation.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ConsultationStatsPeriod {
    TODAY(0),
    LAST_7_DAYS(6),
    LAST_30_DAYS(29),
    LAST_365_DAYS(364),
    ALL(null);

    // 오늘을 뺀 날수이고, null이면 기간을 제한하지 않는다
    private final Integer daysBeforeToday;
}
