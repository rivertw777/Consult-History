package com.consulthistory.consultation.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ConsultationSort {
    CONSULTED_AT_DESC(false, false),
    CONSULTED_AT_ASC(false, true),
    CREATED_AT_DESC(true, false),
    CREATED_AT_ASC(true, true);

    private final boolean byCreatedAt;
    private final boolean ascending;
}
