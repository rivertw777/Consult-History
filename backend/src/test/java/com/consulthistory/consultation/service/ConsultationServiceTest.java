package com.consulthistory.consultation.service;

import com.consulthistory.common.dto.PageResponse;
import com.consulthistory.common.exception.BusinessException;
import com.consulthistory.consultation.domain.Consultation;
import com.consulthistory.consultation.domain.ConsultationStatus;
import com.consulthistory.consultation.domain.ConsultationType;
import com.consulthistory.consultation.dto.ConsultationCreateRequest;
import com.consulthistory.consultation.dto.ConsultationCursor;
import com.consulthistory.consultation.dto.ConsultationDetailResponse;
import com.consulthistory.consultation.dto.ConsultationListItemResponse;
import com.consulthistory.consultation.dto.ConsultationSearchRequest;
import com.consulthistory.consultation.dto.ConsultationSort;
import com.consulthistory.consultation.dto.ConsultationStatsPeriod;
import com.consulthistory.consultation.dto.ConsultationStatsRequest;
import com.consulthistory.consultation.dto.ConsultationStatsResponse;
import com.consulthistory.consultation.dto.ConsultationTypeCount;
import com.consulthistory.consultation.dto.ConsultationUpdateRequest;
import com.consulthistory.consultation.exception.ConsultationExceptionCase;
import com.consulthistory.consultation.mapper.ConsultationMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class ConsultationServiceTest {

    private static final ConsultationCreateRequest REQUEST = new ConsultationCreateRequest(
            "김민수", "01012345678", ConsultationType.COMPLAINT, "요금 문의",
            OffsetDateTime.parse("2026-12-01T10:30:00+09:00"), ConsultationStatus.IN_PROGRESS);

    @Mock
    private ConsultationMapper consultationMapper;

    @InjectMocks
    private ConsultationService consultationService;

    @Nested
    @DisplayName("상담 등록")
    class Create {

        @Nested
        @DisplayName("같은 상담이 없을 때")
        class WhenConsultationIsNew {

            @Test
            @DisplayName("요청한 값을 저장하고, 저장된 행으로 응답한다")
            void savesRequestAndRespondsWithStoredRow() {
                // given
                Consultation stored = Consultation.create("저장된 고객", "0212345678", ConsultationType.ETC,
                        "저장된 내용", REQUEST.consultedAt(), ConsultationStatus.COMPLETED);
                given(consultationMapper.insert(any())).willReturn(Optional.of(stored));

                // when
                ConsultationDetailResponse response = consultationService.create(REQUEST);

                // then
                ArgumentCaptor<Consultation> saved = ArgumentCaptor.captor();
                then(consultationMapper).should().insert(saved.capture());
                assertThat(saved.getValue()).usingRecursiveComparison().isEqualTo(Consultation.create(
                        "김민수", "01012345678", ConsultationType.COMPLAINT, "요금 문의",
                        REQUEST.consultedAt(), ConsultationStatus.IN_PROGRESS));
                assertThat(response).isEqualTo(ConsultationDetailResponse.from(stored));
            }
        }

        @Nested
        @DisplayName("같은 상담이 이미 있을 때")
        class WhenConsultationAlreadyExists {

            @Test
            @DisplayName("중복 등록 예외를 던진다")
            void throwsDuplicateConsultation() {
                // given
                given(consultationMapper.insert(any())).willReturn(Optional.empty());

                // when
                Throwable thrown = catchThrowable(() -> consultationService.create(REQUEST));

                // then
                assertThat(thrown).isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getExceptionCase()).isEqualTo(ConsultationExceptionCase.DUPLICATE_CONSULTATION));
            }
        }
    }

    @Nested
    @DisplayName("상담 상세 조회")
    class Get {

        @Nested
        @DisplayName("상담이 있을 때")
        class WhenConsultationExists {

            @Test
            @DisplayName("상담 상세로 응답한다")
            void respondsWithDetail() {
                // given
                Consultation consultation = consultation(1L);
                given(consultationMapper.findById(1L)).willReturn(Optional.of(consultation));

                // when
                ConsultationDetailResponse response = consultationService.get(1L);

                // then
                assertThat(response).isEqualTo(ConsultationDetailResponse.from(consultation));
            }
        }

        @Nested
        @DisplayName("상담이 없을 때")
        class WhenConsultationIsMissing {

            @Test
            @DisplayName("상담 없음 예외를 던진다")
            void throwsConsultationNotFound() {
                // given
                given(consultationMapper.findById(1L)).willReturn(Optional.empty());

                // when
                Throwable thrown = catchThrowable(() -> consultationService.get(1L));

                // then
                assertThat(thrown).isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getExceptionCase()).isEqualTo(ConsultationExceptionCase.CONSULTATION_NOT_FOUND));
            }
        }
    }

    @Nested
    @DisplayName("상담 수정")
    class Update {

        private static final ConsultationUpdateRequest UPDATE_REQUEST = new ConsultationUpdateRequest(
                "김민수", "01012345678", ConsultationType.COMPLAINT, "요금 문의",
                REQUEST.consultedAt(), ConsultationStatus.COMPLETED, 3);

        @Nested
        @DisplayName("상담이 저장됐을 때")
        class WhenConsultationIsUpdated {

            @Test
            @DisplayName("다시 조회하지 않고 저장된 행으로 응답한다")
            void respondsWithStoredRow() {
                // given
                Consultation stored = consultation(1L);
                given(consultationMapper.update(1L, UPDATE_REQUEST)).willReturn(Optional.of(stored));

                // when
                ConsultationDetailResponse response = consultationService.update(1L, UPDATE_REQUEST);

                // then
                assertThat(response).isEqualTo(ConsultationDetailResponse.from(stored));
                then(consultationMapper).should(never()).findById(any());
            }
        }

        @Nested
        @DisplayName("저장된 행이 없을 때")
        class WhenNothingIsUpdated {

            @Test
            @DisplayName("상담이 있으면 그사이 수정됨 예외를 던진다")
            void throwsStaleConsultation() {
                // given
                given(consultationMapper.update(1L, UPDATE_REQUEST)).willReturn(Optional.empty());
                given(consultationMapper.findById(1L)).willReturn(Optional.of(consultation(1L)));

                // when
                Throwable thrown = catchThrowable(() -> consultationService.update(1L, UPDATE_REQUEST));

                // then
                expectCase(thrown, ConsultationExceptionCase.STALE_CONSULTATION);
            }

            @Test
            @DisplayName("상담이 없으면 상담 없음 예외를 던진다")
            void throwsConsultationNotFound() {
                // given
                given(consultationMapper.update(1L, UPDATE_REQUEST)).willReturn(Optional.empty());
                given(consultationMapper.findById(1L)).willReturn(Optional.empty());

                // when
                Throwable thrown = catchThrowable(() -> consultationService.update(1L, UPDATE_REQUEST));

                // then
                expectCase(thrown, ConsultationExceptionCase.CONSULTATION_NOT_FOUND);
            }
        }

        @Nested
        @DisplayName("다른 상담과 같아질 때")
        class WhenAnotherConsultationIsSame {

            @Test
            @DisplayName("수정 중복 예외를 던진다")
            void throwsDuplicateOnUpdate() {
                // given
                given(consultationMapper.update(1L, UPDATE_REQUEST)).willThrow(new DuplicateKeyException("duplicate"));

                // when
                Throwable thrown = catchThrowable(() -> consultationService.update(1L, UPDATE_REQUEST));

                // then
                expectCase(thrown, ConsultationExceptionCase.DUPLICATE_ON_UPDATE);
            }
        }

        private void expectCase(Throwable thrown, ConsultationExceptionCase expected) {
            assertThat(thrown).isInstanceOfSatisfying(BusinessException.class, ex ->
                    assertThat(ex.getExceptionCase()).isEqualTo(expected));
        }
    }

    @Nested
    @DisplayName("통계 요약 조회")
    class GetStats {

        @Test
        @DisplayName("고른 기간으로 세고, 오늘 건수는 유형을 합치고, 상담이 없는 유형은 0으로 채운다")
        void sumsTodayAndFillsMissingTypes() {
            // given
            given(consultationMapper.countByType(ConsultationStatsPeriod.LAST_7_DAYS)).willReturn(List.of(
                    new ConsultationTypeCount(ConsultationType.INQUIRY, 12, 2),
                    new ConsultationTypeCount(ConsultationType.COMPLAINT, 5, 1)));

            // when
            ConsultationStatsResponse response = consultationService.getStats(
                    new ConsultationStatsRequest(ConsultationStatsPeriod.LAST_7_DAYS));

            // then
            assertThat(response).isEqualTo(new ConsultationStatsResponse(3, Map.of(
                    ConsultationType.INQUIRY, 12L, ConsultationType.COMPLAINT, 5L,
                    ConsultationType.REQUEST, 0L, ConsultationType.ETC, 0L)));
        }

        @Test
        @DisplayName("상담이 하나도 없으면 모두 0으로 응답한다")
        void respondsWithZerosWithoutConsultations() {
            // given
            given(consultationMapper.countByType(ConsultationStatsPeriod.LAST_7_DAYS)).willReturn(List.of());

            // when
            ConsultationStatsResponse response = consultationService.getStats(
                    new ConsultationStatsRequest(ConsultationStatsPeriod.LAST_7_DAYS));

            // then
            assertThat(response.todayCount()).isZero();
            assertThat(response.typeCounts()).containsOnlyKeys(ConsultationType.values())
                    .allSatisfy((type, count) -> assertThat(count).isZero());
        }
    }

    @Nested
    @DisplayName("상담 목록 조회")
    class Search {

        private static final ConsultationSearchRequest FIRST_PAGE =
                new ConsultationSearchRequest(null, 2, null, null, null, null);

        @Nested
        @DisplayName("페이지 크기보다 많이 조회됐을 때")
        class WhenMoreRemain {

            @Test
            @DisplayName("페이지 크기만큼만 담고, 마지막 상담을 다음 커서로 응답한다")
            void respondsWithNextCursor() {
                // given
                Consultation first = consultation(3L);
                Consultation last = consultation(2L);
                given(consultationMapper.search(null, FIRST_PAGE)).willReturn(List.of(first, last, consultation(1L)));

                // when
                PageResponse<ConsultationListItemResponse> response = consultationService.search(FIRST_PAGE);

                // then
                assertThat(response).isEqualTo(new PageResponse<>(
                        List.of(ConsultationListItemResponse.from(first), ConsultationListItemResponse.from(last)),
                        "MjAyNi0xMi0wMVQxMDozMCswOTowMF8y"));
            }

            @Test
            @DisplayName("등록 일시순이면 마지막 상담의 등록 일시로 다음 커서를 만든다")
            void respondsWithCreatedAtCursor() {
                // given
                OffsetDateTime createdAt = OffsetDateTime.parse("2026-12-02T09:00:00.123456+09:00");
                Consultation last = consultation(2L);
                ReflectionTestUtils.setField(last, "createdAt", createdAt);
                ConsultationSearchRequest request =
                        new ConsultationSearchRequest(null, 1, null, null, null, ConsultationSort.CREATED_AT_DESC);
                given(consultationMapper.search(null, request)).willReturn(List.of(last, consultation(1L)));

                // when
                PageResponse<ConsultationListItemResponse> response = consultationService.search(request);

                // then
                assertThat(ConsultationCursor.decode(response.nextCursor()))
                        .isEqualTo(new ConsultationCursor(createdAt, 2L));
            }
        }

        @Nested
        @DisplayName("더 조회할 상담이 없을 때")
        class WhenNothingRemains {

            @ParameterizedTest
            @ValueSource(ints = {0, 1, 2})
            @DisplayName("조회된 상담만 담고, 다음 커서는 비운다")
            void respondsWithoutNextCursor(int count) {
                // given
                List<Consultation> found = LongStream.rangeClosed(1, count)
                        .mapToObj(ConsultationServiceTest::consultation).toList();
                given(consultationMapper.search(null, FIRST_PAGE)).willReturn(found);

                // when
                PageResponse<ConsultationListItemResponse> response = consultationService.search(FIRST_PAGE);

                // then
                assertThat(response.items()).hasSize(count);
                assertThat(response.nextCursor()).isNull();
            }
        }

        @Nested
        @DisplayName("커서가 있을 때")
        class WhenCursorIsGiven {

            @Test
            @DisplayName("앞 응답의 다음 커서를 상담 일시와 ID로 풀어 조회한다")
            void searchesAfterCursor() {
                // given
                ConsultationCursor cursor = new ConsultationCursor(REQUEST.consultedAt(), 2L);
                ConsultationSearchRequest request =
                        new ConsultationSearchRequest(cursor.encode(), 2, null, null, null, null);

                // when
                consultationService.search(request);

                // then
                then(consultationMapper).should().search(cursor, request);
            }

            @ParameterizedTest
            @ValueSource(strings = {"abc", "한글", "MjAyNi0xMi0wMVQxMDozMCswOTowMA", "MjAyNi0xMi0wMVQxMDozMCswOTowMF9h", "7Ja07KCcXzE",
                    "KzMwMDAwMC0wMS0wMVQwMDowMFpfMQ", "LTUwMDAtMDEtMDFUMDA6MDBaXzE"})
            @DisplayName("서버가 발급한 형식이 아니거나 일시가 DB 범위를 벗어나면 조회하지 않고 예외를 던진다")
            void throwsInvalidCursor(String cursor) {
                // given
                ConsultationSearchRequest request = new ConsultationSearchRequest(cursor, 2, null, null, null, null);

                // when
                Throwable thrown = catchThrowable(() -> consultationService.search(request));

                // then
                assertThat(thrown).isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getExceptionCase()).isEqualTo(ConsultationExceptionCase.INVALID_CURSOR));
                then(consultationMapper).should(never()).search(any(), any());
            }
        }
    }

    private static Consultation consultation(long id) {
        Consultation consultation = Consultation.create("김민수", "01012345678", ConsultationType.COMPLAINT,
                null, REQUEST.consultedAt(), ConsultationStatus.IN_PROGRESS);
        ReflectionTestUtils.setField(consultation, "id", id);
        return consultation;
    }
}
