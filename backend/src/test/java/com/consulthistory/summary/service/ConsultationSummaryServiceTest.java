package com.consulthistory.summary.service;

import com.consulthistory.common.exception.BusinessException;
import com.consulthistory.summary.domain.ConsultationSummary;
import com.consulthistory.summary.domain.SummaryCategory;
import com.consulthistory.summary.domain.SummaryProvider;
import com.consulthistory.summary.domain.SummarySentiment;
import com.consulthistory.summary.dto.ConsultationSummaryResponse;
import com.consulthistory.summary.exception.SummaryExceptionCase;
import com.consulthistory.summary.mapper.ConsultationSummaryMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@ExtendWith(MockitoExtension.class)
class ConsultationSummaryServiceTest {

    private static final ConsultationSummary STORED = ConsultationSummary.create(
            1L, "저장된 요약", SummaryCategory.ETC, SummarySentiment.POSITIVE, SummaryProvider.ANTHROPIC, "stored");

    @Mock
    private ConsultationSummaryMapper consultationSummaryMapper;

    @InjectMocks
    private ConsultationSummaryService consultationSummaryService;

    @Nested
    @DisplayName("요약 조회")
    class Get {

        @Test
        @DisplayName("저장된 요약을 돌려준다")
        void returnsStoredSummary() {
            // given
            given(consultationSummaryMapper.findLatestByConsultationId(1L)).willReturn(Optional.of(STORED));

            // when
            ConsultationSummaryResponse response = consultationSummaryService.get(1L);

            // then
            assertThat(response).isEqualTo(ConsultationSummaryResponse.from(STORED));
        }

        @Test
        @DisplayName("요약이 없으면 예외를 던진다")
        void throwsWhenSummaryIsMissing() {
            // given
            given(consultationSummaryMapper.findLatestByConsultationId(1L)).willReturn(Optional.empty());

            // when
            Throwable thrown = catchThrowable(() -> consultationSummaryService.get(1L));

            // then
            assertThat(thrown).isInstanceOfSatisfying(BusinessException.class, ex ->
                    assertThat(ex.getExceptionCase()).isEqualTo(SummaryExceptionCase.SUMMARY_NOT_FOUND));
        }
    }
}
