package com.consulthistory.consultation.service;

import com.consulthistory.common.exception.BusinessException;
import com.consulthistory.consultation.domain.Consultation;
import com.consulthistory.consultation.domain.ConsultationStatus;
import com.consulthistory.consultation.domain.ConsultationType;
import com.consulthistory.consultation.dto.ConsultationCreateRequest;
import com.consulthistory.consultation.dto.ConsultationDetailResponse;
import com.consulthistory.consultation.exception.ConsultationExceptionCase;
import com.consulthistory.consultation.mapper.ConsultationMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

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
}
