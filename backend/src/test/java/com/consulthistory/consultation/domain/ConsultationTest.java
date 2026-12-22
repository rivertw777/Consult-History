package com.consulthistory.consultation.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ConsultationTest {

    private static final OffsetDateTime CONSULTED_AT = OffsetDateTime.parse("2026-12-01T10:30:00+09:00");

    @Nested
    @DisplayName("상담 생성")
    class Create {

        @Test
        @DisplayName("처리 상태를 생략하면 접수로 시작한다")
        void startsAsReceivedWhenStatusIsOmitted() {
            // given
            ConsultationStatus status = null;

            // when
            Consultation consultation = create(status);

            // then
            assertThat(consultation.getStatus()).isEqualTo(ConsultationStatus.RECEIVED);
        }

        @ParameterizedTest
        @EnumSource
        @DisplayName("처리 상태를 지정하면 그대로 따른다")
        void keepsGivenStatus(ConsultationStatus status) {
            // when
            Consultation consultation = create(status);

            // then
            assertThat(consultation.getStatus()).isEqualTo(status);
        }

        private Consultation create(ConsultationStatus status) {
            return Consultation.create("김민수", "01012345678", ConsultationType.INQUIRY, "요금 문의",
                    CONSULTED_AT, status);
        }
    }
}
