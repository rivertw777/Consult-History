package com.consulthistory.summary.service;

import com.consulthistory.common.exception.BusinessException;
import com.consulthistory.consultation.domain.Consultation;
import com.consulthistory.consultation.domain.ConsultationType;
import com.consulthistory.consultation.exception.ConsultationExceptionCase;
import com.consulthistory.consultation.service.ConsultationService;
import com.consulthistory.summary.client.SummaryClient;
import com.consulthistory.summary.client.SummaryResult;
import com.consulthistory.summary.domain.ConsultationSummary;
import com.consulthistory.summary.domain.SummaryCategory;
import com.consulthistory.summary.domain.SummaryFailureReason;
import com.consulthistory.summary.domain.SummaryJob;
import com.consulthistory.summary.domain.SummaryProvider;
import com.consulthistory.summary.domain.SummarySentiment;
import com.consulthistory.summary.dto.SummaryJobResponse;
import com.consulthistory.summary.exception.SummaryExceptionCase;
import com.consulthistory.summary.exception.SummaryFailedException;
import com.consulthistory.summary.mapper.ConsultationSummaryMapper;
import com.consulthistory.summary.mapper.SummaryJobMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class SummaryJobServiceTest {

    private static final String CONTENT = "김민수 고객이 010-1234-5678로 연락 요청";

    @Mock
    private ConsultationService consultationService;

    @Mock
    private SummaryClient summaryClient;

    @Mock
    private SummaryJobMapper summaryJobMapper;

    @Mock
    private ConsultationSummaryMapper consultationSummaryMapper;

    private SummaryJobService summaryJobService;

    @BeforeEach
    void setUp() {
        summaryJobService = new SummaryJobService(consultationService, summaryClient, summaryJobMapper,
                consultationSummaryMapper, new TransactionTemplate(mock(PlatformTransactionManager.class)));
    }

    @Nested
    @DisplayName("요약 요청")
    class Request {

        @Test
        @DisplayName("추가한 작업을 돌려주고 LLM은 호출하지 않는다")
        void returnsNewJob() {
            // given
            SummaryJob job = job(0);
            given(summaryJobMapper.insert(1L)).willReturn(Optional.of(job));

            // when
            SummaryJobResponse response = summaryJobService.request(1L);

            // then
            assertThat(response).isEqualTo(SummaryJobResponse.from(job));
            then(summaryClient).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("진행 중인 작업이 있으면 그 작업을 돌려준다")
        void returnsActiveJob() {
            // given
            SummaryJob active = job(1);
            given(summaryJobMapper.insert(1L)).willReturn(Optional.empty());
            given(summaryJobMapper.findLatestByConsultationId(1L)).willReturn(Optional.of(active));

            // when
            SummaryJobResponse response = summaryJobService.request(1L);

            // then
            assertThat(response).isEqualTo(SummaryJobResponse.from(active));
        }

        @Test
        @DisplayName("없는 상담이면 예외를 던진다")
        void throwsWhenConsultationIsMissing() {
            // given
            given(summaryJobMapper.insert(1L)).willReturn(Optional.empty());
            given(summaryJobMapper.findLatestByConsultationId(1L)).willReturn(Optional.empty());

            // when
            Throwable thrown = catchThrowable(() -> summaryJobService.request(1L));

            // then
            assertThat(thrown).isInstanceOfSatisfying(BusinessException.class, ex ->
                    assertThat(ex.getExceptionCase()).isEqualTo(ConsultationExceptionCase.CONSULTATION_NOT_FOUND));
        }
    }

    @Nested
    @DisplayName("최근 작업 조회")
    class GetLatest {

        @Test
        @DisplayName("요청한 적이 없으면 예외를 던진다")
        void throwsWhenJobIsMissing() {
            // given
            given(summaryJobMapper.findLatestByConsultationId(1L)).willReturn(Optional.empty());

            // when
            Throwable thrown = catchThrowable(() -> summaryJobService.getLatest(1L));

            // then
            assertThat(thrown).isInstanceOfSatisfying(BusinessException.class, ex ->
                    assertThat(ex.getExceptionCase()).isEqualTo(SummaryExceptionCase.SUMMARY_JOB_NOT_FOUND));
        }
    }

    @Nested
    @DisplayName("작업 처리")
    class ProcessNext {

        @Test
        @DisplayName("가져올 작업이 없으면 아무것도 하지 않는다")
        void doesNothingWithoutJob() {
            // given
            given(summaryJobMapper.claimNext()).willReturn(Optional.empty());

            // when
            summaryJobService.processNext();

            // then
            then(summaryClient).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("개인정보를 가린 내용으로 요약하고, 작업을 완료한 뒤 원문과 함께 저장한다")
        void summarizesMaskedContentAndStoresResult() {
            // given
            SummaryJob job = givenClaimed(1);
            givenConsultation();
            given(summaryClient.summarize("[고객명] 고객이 [전화번호]로 연락 요청")).willReturn(result());
            given(summaryJobMapper.complete(job)).willReturn(1);

            // when
            summaryJobService.processNext();

            // then
            ArgumentCaptor<ConsultationSummary> saved = ArgumentCaptor.captor();
            then(consultationSummaryMapper).should().insert(saved.capture(), eq(CONTENT));
            assertThat(saved.getValue()).usingRecursiveComparison().isEqualTo(ConsultationSummary.create(
                    1L, "연락을 요청함.", SummaryCategory.BILLING, SummarySentiment.NEUTRAL, SummaryProvider.MOCK, "mock"));
        }

        @Test
        @DisplayName("다른 워커가 다시 가져간 작업이면 요약을 저장하지 않는다")
        void discardsResultOfReclaimedJob() {
            // given
            SummaryJob job = givenClaimed(1);
            givenConsultation();
            given(summaryClient.summarize(any())).willReturn(result());
            given(summaryJobMapper.complete(job)).willReturn(0);

            // when
            summaryJobService.processNext();

            // then
            then(consultationSummaryMapper).should(never()).insert(any(), any());
        }

        @Test
        @DisplayName("일시적인 실패면 알려 준 대기 시간 뒤에 다시 시도한다")
        void schedulesRetry() {
            // given
            SummaryJob job = givenClaimed(1);
            givenConsultation();
            given(summaryClient.summarize(any())).willThrow(
                    new SummaryFailedException(SummaryFailureReason.RATE_LIMITED, Duration.ofSeconds(30)));

            // when
            summaryJobService.processNext();

            // then
            then(summaryJobMapper).should().retry(job, SummaryFailureReason.RATE_LIMITED, 30);
            then(summaryJobMapper).should(never()).fail(any(), any());
        }

        @Test
        @DisplayName("세 번째도 실패하면 작업을 실패로 끝낸다")
        void failsAfterThirdAttempt() {
            // given
            SummaryJob job = givenClaimed(3);
            givenConsultation();
            given(summaryClient.summarize(any()))
                    .willThrow(new SummaryFailedException(SummaryFailureReason.PROVIDER_ERROR));

            // when
            summaryJobService.processNext();

            // then
            then(summaryJobMapper).should().fail(job, SummaryFailureReason.PROVIDER_ERROR);
        }

        @Test
        @DisplayName("예상하지 못한 오류가 나도 예외를 던지지 않고 작업을 실패로 끝낸다")
        void failsOnUnexpectedError() {
            // given
            SummaryJob job = givenClaimed(1);
            given(consultationService.getConsultation(1L)).willThrow(new IllegalStateException("unexpected"));

            // when
            summaryJobService.processNext();

            // then
            then(summaryJobMapper).should().fail(job, SummaryFailureReason.UNEXPECTED);
        }

        @Test
        @DisplayName("세 번 시도한 작업이 또 멈췄으면 LLM을 호출하지 않고 실패로 끝낸다")
        void givesUpAbandonedJob() {
            // given
            SummaryJob job = givenClaimed(4);

            // when
            summaryJobService.processNext();

            // then
            then(summaryClient).shouldHaveNoInteractions();
            then(summaryJobMapper).should().fail(job, SummaryFailureReason.ABANDONED);
        }

        private SummaryJob givenClaimed(int attempts) {
            SummaryJob job = job(attempts);
            given(summaryJobMapper.claimNext()).willReturn(Optional.of(job));
            return job;
        }

        private void givenConsultation() {
            given(consultationService.getConsultation(1L)).willReturn(Consultation.create("김민수", "01099998888",
                    ConsultationType.REQUEST, CONTENT, OffsetDateTime.parse("2026-12-01T10:30:00+09:00"), null));
        }

        private SummaryResult result() {
            return new SummaryResult("연락을 요청함.", SummaryCategory.BILLING, SummarySentiment.NEUTRAL,
                    SummaryProvider.MOCK, "mock");
        }
    }

    private static SummaryJob job(int attempts) {
        SummaryJob job = BeanUtils.instantiateClass(SummaryJob.class);
        ReflectionTestUtils.setField(job, "id", 10L);
        ReflectionTestUtils.setField(job, "consultationId", 1L);
        ReflectionTestUtils.setField(job, "attempts", attempts);
        return job;
    }
}
