package com.consulthistory.consultation.controller;

import com.consulthistory.common.exception.BusinessException;
import com.consulthistory.consultation.domain.ConsultationStatus;
import com.consulthistory.consultation.domain.ConsultationType;
import com.consulthistory.consultation.dto.ConsultationCreateRequest;
import com.consulthistory.consultation.dto.ConsultationDetailResponse;
import com.consulthistory.consultation.exception.ConsultationExceptionCase;
import com.consulthistory.consultation.service.ConsultationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ConsultationController.class)
class ConsultationControllerTest {

    private static final String BODY = """
            {
              "customerName": "김민수",
              "customerPhone": "01012345678",
              "type": "COMPLAINT",
              "content": "요금 문의",
              "consultedAt": "2026-12-01T10:30:00+09:00",
              "status": "IN_PROGRESS"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ConsultationService consultationService;

    @Nested
    @DisplayName("상담 등록")
    class Create {

        @Nested
        @DisplayName("올바른 요청일 때")
        class WhenRequestIsValid {

            @Test
            @DisplayName("201과 상담 상세를 응답한다")
            void respondsCreatedWithDetail() throws Exception {
                // given
                OffsetDateTime consultedAt = OffsetDateTime.parse("2026-12-01T10:30:00+09:00");
                OffsetDateTime createdAt = OffsetDateTime.parse("2026-12-01T10:41:12+09:00");
                given(consultationService.create(any())).willReturn(new ConsultationDetailResponse(
                        1L, "김민수", "01012345678", ConsultationType.COMPLAINT, "요금 문의",
                        consultedAt, ConsultationStatus.IN_PROGRESS, createdAt, createdAt));

                // when
                ResultActions result = postBody(BODY);

                // then
                result.andExpect(status().isCreated())
                        .andExpect(content().json("""
                                {
                                  "id": 1,
                                  "customerName": "김민수",
                                  "customerPhone": "01012345678",
                                  "type": "COMPLAINT",
                                  "content": "요금 문의",
                                  "consultedAt": "2026-12-01T10:30:00+09:00",
                                  "status": "IN_PROGRESS",
                                  "createdAt": "2026-12-01T10:41:12+09:00",
                                  "updatedAt": "2026-12-01T10:41:12+09:00"
                                }
                                """));
            }

            @ParameterizedTest
            @ValueSource(strings = {"2026-12-01T10:30:15+09:00", "2026-12-01T10:30+09:00", "2026-12-01T01:30:00Z"})
            @DisplayName("앞뒤 공백, 하이픈, 초를 없앤 값을 서비스에 넘긴다")
            void passesNormalizedValues(String consultedAt) throws Exception {
                // given
                String body = BODY.replace("김민수", " 김민수 ")
                        .replace("01012345678", "010-1234-5678")
                        .replace("2026-12-01T10:30:00+09:00", consultedAt);

                // when
                ResultActions result = postBody(body);

                // then
                result.andExpect(status().isCreated());
                ConsultationCreateRequest request = capturedRequest();
                assertThat(request.customerName()).isEqualTo("김민수");
                assertThat(request.customerPhone()).isEqualTo("01012345678");
                assertThat(request.consultedAt()).isEqualTo("2026-12-01T10:30:00+09:00");
            }

            @Test
            @DisplayName("처리 상태는 생략할 수 있다")
            void acceptsMissingStatus() throws Exception {
                // when
                ResultActions result = postBody(BODY.replace("\"status\": \"IN_PROGRESS\"", "\"unused\": null"));

                // then
                result.andExpect(status().isCreated());
                assertThat(capturedRequest().status()).isNull();
            }

            @Test
            @DisplayName("고객명 50자, 상담 내용 10,000자까지 받는다")
            void acceptsMaximumLengths() throws Exception {
                // when
                ResultActions result = postBody(
                        BODY.replace("김민수", "가".repeat(50)).replace("요금 문의", "가".repeat(10_000)));

                // then
                result.andExpect(status().isCreated());
            }

            @Test
            @DisplayName("2000년 1월 1일 0시(한국 시간)와 이모지를 받는다")
            void acceptsEarliestConsultedAtAndEmoji() throws Exception {
                // when
                ResultActions result = postBody(
                        BODY.replace("2026-12-01T10:30:00", "2000-01-01T00:00:00").replace("요금 문의", "요금 문의 😀"));

                // then
                result.andExpect(status().isCreated());
                assertThat(capturedRequest().content()).isEqualTo("요금 문의 😀");
            }

            private ConsultationCreateRequest capturedRequest() {
                ArgumentCaptor<ConsultationCreateRequest> request = ArgumentCaptor.captor();
                then(consultationService).should().create(request.capture());
                return request.getValue();
            }
        }

        @Nested
        @DisplayName("검증에 실패할 때")
        class WhenValidationFails {

            @Test
            @DisplayName("실패한 항목을 모두 errors로 응답하고 저장하지 않는다")
            void respondsWithEveryFailedField() throws Exception {
                // when
                ResultActions result = postBody("{}");

                // then
                result.andExpect(status().isBadRequest())
                        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.title").value("Bad Request"))
                        .andExpect(jsonPath("$.status").value(400))
                        .andExpect(jsonPath("$.detail").value("입력값이 올바르지 않습니다."))
                        .andExpect(jsonPath("$.instance").value("/api/consultations"))
                        .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder(
                                "customerName", "customerPhone", "type", "content", "consultedAt")))
                        .andExpect(jsonPath("$.errors[*].message").value(containsInAnyOrder(
                                "고객명을 입력해 주세요.", "연락처를 입력해 주세요.", "상담 유형을 선택해 주세요.",
                                "상담 내용을 입력해 주세요.", "상담 일시를 입력해 주세요.")));
                then(consultationService).should(never()).create(any());
            }

            @ParameterizedTest
            @CsvSource(delimiter = '|', value = {
                    "김민수      | \\t\\n          | customerName  | 고객명을 입력해 주세요.",
                    "김민수      | 김\\u0000      | customerName  | 사용할 수 없는 문자가 포함되어 있습니다.",
                    "01012345678 | 010 1234 5678   | customerPhone | 연락처는 숫자 8~15자리로 입력해 주세요.",
                    "01012345678 | +821012345678   | customerPhone | 연락처는 숫자 8~15자리로 입력해 주세요.",
                    "01012345678 | 1234567         | customerPhone | 연락처는 숫자 8~15자리로 입력해 주세요.",
                    "01012345678 | 1234567890123456 | customerPhone | 연락처는 숫자 8~15자리로 입력해 주세요.",
                    "요금 문의   | \\t\\n          | content       | 상담 내용을 입력해 주세요.",
                    "요금 문의   | 요금\\u0000    | content       | 사용할 수 없는 문자가 포함되어 있습니다.",
                    "김민수      | \\u00a0         | customerName  | 고객명을 입력해 주세요.",
                    "김민수      | \\u202f\\u2007\\u200b | customerName | 고객명을 입력해 주세요.",
                    "요금 문의   | \\u3000\\u200b\\n    | content       | 상담 내용을 입력해 주세요.",
                    "김민수      | 김\\ud800      | customerName  | 사용할 수 없는 문자가 포함되어 있습니다.",
                    "요금 문의   | \\u00a0         | content       | 상담 내용을 입력해 주세요.",
                    "요금 문의   | 요금\\ud800    | content       | 사용할 수 없는 문자가 포함되어 있습니다.",
                    "2026-12-01  | 2999-12-01      | consultedAt   | 상담 일시는 현재보다 늦을 수 없습니다.",
                    "2026-12-01T10:30:00 | 1999-12-31T23:59:59 | consultedAt | 상담 일시는 2000년 1월 1일 이후로 입력해 주세요.",
                    "2026-12-01  | -9999-01-01     | consultedAt   | 상담 일시는 2000년 1월 1일 이후로 입력해 주세요.",
            })
            @DisplayName("규칙을 어긴 항목과 문구를 응답한다")
            void respondsWithViolation(String valid, String invalid, String field, String message) throws Exception {
                // when
                ResultActions result = postBody(BODY.replace(valid, invalid));

                // then
                expectViolation(result, field, message);
            }

            @Test
            @DisplayName("고객명 51자는 거부한다")
            void rejectsTooLongCustomerName() throws Exception {
                // when
                ResultActions result = postBody(BODY.replace("김민수", "가".repeat(51)));

                // then
                expectViolation(result, "customerName", "고객명은 50자 이하로 입력해 주세요.");
            }

            @Test
            @DisplayName("상담 내용 10,001자는 거부한다")
            void rejectsTooLongContent() throws Exception {
                // when
                ResultActions result = postBody(BODY.replace("요금 문의", "가".repeat(10_001)));

                // then
                expectViolation(result, "content", "상담 내용은 10,000자 이하로 입력해 주세요.");
            }

            private void expectViolation(ResultActions result, String field, String message) throws Exception {
                result.andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.errors[?(@.field == '%s')].message", field).value(hasItem(message)));
            }
        }

        @Nested
        @DisplayName("요청 형식이 잘못됐을 때")
        class WhenRequestIsMalformed {

            @ParameterizedTest
            @CsvSource(delimiter = '|', value = {
                    "{             | [",
                    "+09:00        | ''",
                    "2026-12-01T   | 어제",
                    "\"2026-12-01T10:30:00+09:00\" | 1764552600",
                    "2026-12-01T10:30:00+09:00     | 1764552600",
                    "\"01012345678\" | 1012345678",
                    "\"김민수\"    | 1.5",
                    "\"요금 문의\" | true",
                    "COMPLAINT     | ABC",
                    "COMPLAINT     | 1",
                    "\"COMPLAINT\" | 1",
                    "IN_PROGRESS   | ABC",
                    "IN_PROGRESS   | ''",
            })
            @DisplayName("errors 없이 400을 응답한다")
            void respondsBadRequestWithoutErrors(String valid, String malformed) throws Exception {
                // when
                ResultActions result = postBody(BODY.replace(valid, malformed));

                // then
                result.andExpect(status().isBadRequest())
                        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.detail").value("요청 형식이 올바르지 않습니다."))
                        .andExpect(jsonPath("$.errors").doesNotExist());
            }
        }

        @Nested
        @DisplayName("URI 인코딩이 깨졌을 때")
        class WhenUriIsMalformed {

            @Test
            @DisplayName("400을 응답한다")
            void respondsBadRequest() throws Exception {
                // when
                ResultActions result = mockMvc.perform(post("/api/consultations").with(request -> {
                    request.setRequestURI("/api/consultations;a=%zz");
                    return request;
                }));

                // then
                result.andExpect(status().isBadRequest())
                        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.detail").value("요청 형식이 올바르지 않습니다."))
                        .andExpect(jsonPath("$.instance").value("/api/consultations;a=%25zz"));
            }
        }

        @Nested
        @DisplayName("JSON 응답을 받지 않는 요청일 때")
        class WhenJsonIsNotAcceptable {

            @Test
            @DisplayName("저장하지 않고 406을 응답한다")
            void respondsNotAcceptableWithoutSaving() throws Exception {
                // when
                ResultActions result = mockMvc.perform(post("/api/consultations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_XML)
                        .content(BODY));

                // then
                result.andExpect(status().isNotAcceptable());
                then(consultationService).should(never()).create(any());
            }
        }

        @Nested
        @DisplayName("같은 상담이 이미 있을 때")
        class WhenConsultationAlreadyExists {

            @Test
            @DisplayName("409를 응답한다")
            void respondsConflict() throws Exception {
                // given
                given(consultationService.create(any()))
                        .willThrow(new BusinessException(ConsultationExceptionCase.DUPLICATE_CONSULTATION));

                // when
                ResultActions result = postBody(BODY);

                // then
                result.andExpect(status().isConflict())
                        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.title").value("Conflict"))
                        .andExpect(jsonPath("$.status").value(409))
                        .andExpect(jsonPath("$.detail").value("이미 등록된 상담입니다. 목록에서 확인해 주세요."))
                        .andExpect(jsonPath("$.instance").value("/api/consultations"))
                        .andExpect(jsonPath("$.errors").doesNotExist());
            }
        }

        @Nested
        @DisplayName("예상하지 못한 오류가 났을 때")
        class WhenUnexpectedErrorOccurs {

            @Test
            @DisplayName("원인을 숨기고 500을 응답한다")
            void respondsInternalServerErrorWithoutCause() throws Exception {
                // given
                given(consultationService.create(any())).willThrow(new IllegalStateException("secret cause"));

                // when
                ResultActions result = postBody(BODY);

                // then
                result.andExpect(status().isInternalServerError())
                        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.detail").value("일시적인 오류가 발생했습니다."))
                        .andExpect(jsonPath("$.errors").doesNotExist());
            }
        }

        private ResultActions postBody(String body) throws Exception {
            return mockMvc.perform(post("/api/consultations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body));
        }
    }
}
