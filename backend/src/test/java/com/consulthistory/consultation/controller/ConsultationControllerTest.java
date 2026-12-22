package com.consulthistory.consultation.controller;

import com.consulthistory.common.dto.PageResponse;
import com.consulthistory.common.exception.BusinessException;
import com.consulthistory.consultation.domain.ConsultationStatus;
import com.consulthistory.consultation.domain.ConsultationType;
import com.consulthistory.consultation.dto.ConsultationCreateRequest;
import com.consulthistory.consultation.dto.ConsultationDetailResponse;
import com.consulthistory.consultation.dto.ConsultationListItemResponse;
import com.consulthistory.consultation.dto.ConsultationSearchRequest;
import com.consulthistory.consultation.dto.ConsultationSort;
import com.consulthistory.consultation.dto.ConsultationStatsPeriod;
import com.consulthistory.consultation.dto.ConsultationStatsRequest;
import com.consulthistory.consultation.dto.ConsultationStatsResponse;
import com.consulthistory.consultation.dto.ConsultationUpdateRequest;
import com.consulthistory.consultation.exception.ConsultationExceptionCase;
import com.consulthistory.consultation.service.ConsultationService;
import org.apache.tomcat.util.http.InvalidParameterException;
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
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
                        consultedAt, ConsultationStatus.IN_PROGRESS, createdAt, createdAt, 0));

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
                                  "updatedAt": "2026-12-01T10:41:12+09:00",
                                  "version": 0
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

    @Nested
    @DisplayName("상담 상세 조회")
    class Get {

        @Test
        @DisplayName("상담이 있으면 200과 상담 상세를 응답한다")
        void respondsWithDetail() throws Exception {
            // given
            OffsetDateTime consultedAt = OffsetDateTime.parse("2026-12-01T10:30:00+09:00");
            given(consultationService.get(1L)).willReturn(new ConsultationDetailResponse(
                    1L, "김민수", "01012345678", ConsultationType.COMPLAINT, "첫 줄\n둘째 줄",
                    consultedAt, ConsultationStatus.COMPLETED, consultedAt.plusMinutes(11), consultedAt.plusHours(1), 3));

            // when
            ResultActions result = mockMvc.perform(get("/api/consultations/1"));

            // then
            result.andExpect(status().isOk())
                    .andExpect(content().json("""
                            {
                              "id": 1,
                              "customerName": "김민수",
                              "customerPhone": "01012345678",
                              "type": "COMPLAINT",
                              "content": "첫 줄\\n둘째 줄",
                              "consultedAt": "2026-12-01T10:30:00+09:00",
                              "status": "COMPLETED",
                              "createdAt": "2026-12-01T10:41:00+09:00",
                              "updatedAt": "2026-12-01T11:30:00+09:00",
                              "version": 3
                            }
                            """, JsonCompareMode.STRICT));
        }

        @Test
        @DisplayName("없는 상담이면 404를 응답한다")
        void respondsNotFound() throws Exception {
            // given
            given(consultationService.get(999L))
                    .willThrow(new BusinessException(ConsultationExceptionCase.CONSULTATION_NOT_FOUND));

            // when
            ResultActions result = mockMvc.perform(get("/api/consultations/999"));

            // then
            result.andExpect(status().isNotFound())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(content().json("""
                            {
                              "title": "Not Found",
                              "status": 404,
                              "detail": "상담을 찾을 수 없습니다.",
                              "instance": "/api/consultations/999"
                            }
                            """, JsonCompareMode.STRICT));
        }

        @ParameterizedTest
        @ValueSource(strings = {"abc", "1.5", "99999999999999999999"})
        @DisplayName("ID가 숫자가 아니거나 범위를 벗어나면 errors 없이 400을 응답한다")
        void respondsBadRequest(String id) throws Exception {
            // when
            ResultActions result = mockMvc.perform(get("/api/consultations/" + id));

            // then
            result.andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("요청 형식이 올바르지 않습니다."))
                    .andExpect(jsonPath("$.errors").doesNotExist());
            then(consultationService).should(never()).get(any());
        }
    }

    @Nested
    @DisplayName("상담 수정")
    class Update {

        private static final String UPDATE_BODY =
                BODY.replace("\"status\": \"IN_PROGRESS\"", "\"status\": \"IN_PROGRESS\", \"version\": 3");

        @Nested
        @DisplayName("올바른 요청일 때")
        class WhenRequestIsValid {

            @Test
            @DisplayName("200과 수정된 상담 상세를 응답한다")
            void respondsWithUpdatedDetail() throws Exception {
                // given
                OffsetDateTime consultedAt = OffsetDateTime.parse("2026-12-01T10:30:00+09:00");
                given(consultationService.update(any(), any())).willReturn(new ConsultationDetailResponse(
                        1L, "김민수", "01012345678", ConsultationType.COMPLAINT, "요금 문의", consultedAt,
                        ConsultationStatus.IN_PROGRESS, consultedAt.plusMinutes(11), consultedAt.plusHours(1), 4));

                // when
                ResultActions result = putBody(UPDATE_BODY);

                // then
                result.andExpect(status().isOk())
                        .andExpect(content().json("""
                                {
                                  "id": 1,
                                  "customerName": "김민수",
                                  "customerPhone": "01012345678",
                                  "type": "COMPLAINT",
                                  "content": "요금 문의",
                                  "consultedAt": "2026-12-01T10:30:00+09:00",
                                  "status": "IN_PROGRESS",
                                  "createdAt": "2026-12-01T10:41:00+09:00",
                                  "updatedAt": "2026-12-01T11:30:00+09:00",
                                  "version": 4
                                }
                                """, JsonCompareMode.STRICT));
            }

            @Test
            @DisplayName("ID와, 앞뒤 공백·하이픈·초를 없앤 값을 서비스에 넘긴다")
            void passesIdAndNormalizedValues() throws Exception {
                // given
                String body = UPDATE_BODY.replace("김민수", " 김민수 ")
                        .replace("01012345678", "010-1234-5678")
                        .replace("10:30:00", "10:30:15");

                // when
                ResultActions result = putBody(body);

                // then
                result.andExpect(status().isOk());
                ArgumentCaptor<ConsultationUpdateRequest> captor = ArgumentCaptor.captor();
                then(consultationService).should().update(eq(1L), captor.capture());
                ConsultationUpdateRequest request = captor.getValue();
                assertThat(request.consultedAt()).isEqualTo("2026-12-01T10:30:00+09:00");
                assertThat(request).isEqualTo(new ConsultationUpdateRequest(
                        "김민수", "01012345678", ConsultationType.COMPLAINT, "요금 문의",
                        request.consultedAt(), ConsultationStatus.IN_PROGRESS, 3));
            }
        }

        @Nested
        @DisplayName("검증에 실패할 때")
        class WhenValidationFails {

            @Test
            @DisplayName("처리 상태와 수정 버전을 포함해 빠진 항목을 모두 errors로 응답하고 저장하지 않는다")
            void respondsWithEveryMissingField() throws Exception {
                // when
                ResultActions result = putBody("{}");

                // then
                result.andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.detail").value("입력값이 올바르지 않습니다."))
                        .andExpect(jsonPath("$.instance").value("/api/consultations/1"))
                        .andExpect(jsonPath("$.errors[*].message").value(containsInAnyOrder(
                                "고객명을 입력해 주세요.", "연락처를 입력해 주세요.", "상담 유형을 선택해 주세요.",
                                "상담 내용을 입력해 주세요.", "상담 일시를 입력해 주세요.",
                                "처리 상태를 선택해 주세요.", "수정 버전이 필요합니다.")));
                then(consultationService).should(never()).update(any(), any());
            }

            @ParameterizedTest
            @CsvSource(delimiter = '|', value = {
                    "김민수      | \\t\\n        | customerName  | 고객명을 입력해 주세요.",
                    "김민수      | 김\\u0000    | customerName  | 사용할 수 없는 문자가 포함되어 있습니다.",
                    "01012345678 | 010 1234 5678 | customerPhone | 연락처는 숫자 8~15자리로 입력해 주세요.",
                    "요금 문의   | \\t\\n        | content       | 상담 내용을 입력해 주세요.",
                    "요금 문의   | 요금\\u0000  | content       | 사용할 수 없는 문자가 포함되어 있습니다.",
                    "2026-12-01  | 2999-12-01    | consultedAt   | 상담 일시는 현재보다 늦을 수 없습니다.",
                    "2026-12-01  | 1999-12-31    | consultedAt   | 상담 일시는 2000년 1월 1일 이후로 입력해 주세요.",
            })
            @DisplayName("등록과 같은 규칙과 문구로 거부한다")
            void respondsWithViolation(String valid, String invalid, String field, String message) throws Exception {
                // when
                ResultActions result = putBody(UPDATE_BODY.replace(valid, invalid));

                // then
                expectViolation(result, field, message);
            }

            @Test
            @DisplayName("고객명 51자와 상담 내용 10,001자는 거부한다")
            void rejectsTooLongValues() throws Exception {
                // when
                ResultActions result = putBody(UPDATE_BODY
                        .replace("김민수", "가".repeat(51)).replace("요금 문의", "가".repeat(10_001)));

                // then
                expectViolation(result, "customerName", "고객명은 50자 이하로 입력해 주세요.");
                expectViolation(result, "content", "상담 내용은 10,000자 이하로 입력해 주세요.");
            }

            private void expectViolation(ResultActions result, String field, String message) throws Exception {
                result.andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.errors[?(@.field == '%s')].message", field).value(hasItem(message)));
                then(consultationService).should(never()).update(any(), any());
            }
        }

        @Nested
        @DisplayName("요청 형식이 잘못됐을 때")
        class WhenRequestIsMalformed {

            @ParameterizedTest
            @CsvSource(delimiter = '|', value = {
                    "/1   | {           | [",
                    "/1   | IN_PROGRESS | ABC",
                    "/1   | : 3         | : \"abc\"",
                    "/abc | {           | {",
                    "/99999999999999999999 | { | {",
            })
            @DisplayName("errors 없이 400을 응답한다")
            void respondsBadRequestWithoutErrors(String path, String valid, String malformed) throws Exception {
                // when
                ResultActions result = mockMvc.perform(put("/api/consultations" + path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_BODY.replace(valid, malformed)));

                // then
                result.andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.detail").value("요청 형식이 올바르지 않습니다."))
                        .andExpect(jsonPath("$.errors").doesNotExist());
                then(consultationService).should(never()).update(any(), any());
            }
        }

        @Nested
        @DisplayName("수정할 수 없을 때")
        class WhenUpdateIsRejected {

            @ParameterizedTest
            @CsvSource(delimiter = '|', value = {
                    "CONSULTATION_NOT_FOUND | 404 | 상담을 찾을 수 없습니다.",
                    "DUPLICATE_ON_UPDATE    | 409 | 고객명, 연락처, 상담 유형, 상담 일시가 모두 같은 상담이 이미 있습니다.",
                    "STALE_CONSULTATION     | 409 | 그사이 수정된 상담입니다. 최신 내용을 확인한 뒤 다시 수정해 주세요.",
            })
            @DisplayName("원인에 맞는 상태와 문구를 응답한다")
            void respondsWithReason(ConsultationExceptionCase reason, int status, String detail) throws Exception {
                // given
                given(consultationService.update(any(), any())).willThrow(new BusinessException(reason));

                // when
                ResultActions result = putBody(UPDATE_BODY);

                // then
                result.andExpect(status().is(status))
                        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.detail").value(detail))
                        .andExpect(jsonPath("$.instance").value("/api/consultations/1"))
                        .andExpect(jsonPath("$.errors").doesNotExist());
            }
        }

        private ResultActions putBody(String body) throws Exception {
            return mockMvc.perform(put("/api/consultations/1")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body));
        }
    }

    @Nested
    @DisplayName("통계 요약 조회")
    class GetStats {

        @Test
        @DisplayName("200과 오늘 건수, 유형별 건수를 응답한다")
        void respondsWithStats() throws Exception {
            // given
            given(consultationService.getStats(any())).willReturn(new ConsultationStatsResponse(3, Map.of(
                    ConsultationType.INQUIRY, 12L, ConsultationType.COMPLAINT, 5L,
                    ConsultationType.REQUEST, 0L, ConsultationType.ETC, 1L)));

            // when
            ResultActions result = mockMvc.perform(get("/api/consultations/stats"));

            // then
            result.andExpect(status().isOk())
                    .andExpect(content().json("""
                            {
                              "todayCount": 3,
                              "typeCounts": { "INQUIRY": 12, "COMPLAINT": 5, "REQUEST": 0, "ETC": 1 }
                            }
                            """, JsonCompareMode.STRICT));
        }

        @ParameterizedTest
        @CsvSource({
                "/api/consultations/stats,                    TODAY",
                "/api/consultations/stats?period=,            TODAY",
                "/api/consultations/stats?period=LAST_7_DAYS, LAST_7_DAYS",
                "/api/consultations/stats?period=ALL,         ALL",
        })
        @DisplayName("고른 기간을 서비스에 넘기고, 생략하거나 빈 값이면 오늘로 조회한다")
        void passesPeriod(String url, ConsultationStatsPeriod expected) throws Exception {
            // when
            ResultActions result = mockMvc.perform(get(url));

            // then
            result.andExpect(status().isOk());
            then(consultationService).should().getStats(new ConsultationStatsRequest(expected));
        }

        @Test
        @DisplayName("정해진 기간이 아니면 400과 해당 파라미터를 errors로 응답한다")
        void rejectsUnknownPeriod() throws Exception {
            // when
            ResultActions result = mockMvc.perform(get("/api/consultations/stats").param("period", "ABC"));

            // then
            result.andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.detail").value("입력값이 올바르지 않습니다."))
                    .andExpect(jsonPath("$.errors.length()").value(1))
                    .andExpect(jsonPath("$.errors[0].field").value("period"))
                    .andExpect(jsonPath("$.errors[0].message").value("값의 형식이 올바르지 않습니다."));
            then(consultationService).should(never()).getStats(any());
        }
    }

    @Nested
    @DisplayName("상담 목록 조회")
    class Search {

        @Nested
        @DisplayName("올바른 요청일 때")
        class WhenRequestIsValid {

            @Test
            @DisplayName("200과 상담 내용을 뺀 목록, 다음 커서를 응답한다")
            void respondsWithPageWithoutContent() throws Exception {
                // given
                OffsetDateTime time = OffsetDateTime.parse("2026-12-01T10:30:00+09:00");
                given(consultationService.search(any())).willReturn(new PageResponse<>(
                        List.of(new ConsultationListItemResponse(1L, "김민수", "01012345678", ConsultationType.COMPLAINT,
                                time, ConsultationStatus.RECEIVED, time, time)), "MjAyNi0xMi0wMVQxMDozMCswOTowMF8x"));

                // when
                ResultActions result = mockMvc.perform(get("/api/consultations"));

                // then
                result.andExpect(status().isOk())
                        .andExpect(content().json("""
                                {
                                  "items": [
                                    {
                                      "id": 1,
                                      "customerName": "김민수",
                                      "customerPhone": "01012345678",
                                      "type": "COMPLAINT",
                                      "consultedAt": "2026-12-01T10:30:00+09:00",
                                      "status": "RECEIVED",
                                      "createdAt": "2026-12-01T10:30:00+09:00",
                                      "updatedAt": "2026-12-01T10:30:00+09:00"
                                    }
                                  ],
                                  "nextCursor": "MjAyNi0xMi0wMVQxMDozMCswOTowMF8x"
                                }
                                """, JsonCompareMode.STRICT));
            }

            @Test
            @DisplayName("지정한 조건을 서비스에 넘기고, 검색어의 앞뒤 공백을 없앤다")
            void passesGivenConditions() throws Exception {
                // when
                ResultActions result = mockMvc.perform(get("/api/consultations")
                        .param("cursor", "MjAyNi0xMi0wMVQxMDozMCswOTowMF8x").param("size", "100").param("type", "COMPLAINT")
                        .param("status", "RECEIVED").param("customerName", " 김민수 ").param("sort", "CREATED_AT_ASC"));

                // then
                result.andExpect(status().isOk());
                then(consultationService).should().search(new ConsultationSearchRequest(
                        "MjAyNi0xMi0wMVQxMDozMCswOTowMF8x",
                        100, ConsultationType.COMPLAINT, ConsultationStatus.RECEIVED, "김민수",
                        ConsultationSort.CREATED_AT_ASC));
            }

            @ParameterizedTest
            @ValueSource(strings = {"", "?cursor=&size=&type=&status=&customerName=&sort=", "?customerName=%20%09"})
            @DisplayName("생략하거나 빈 값이면 기본값을 쓰고 조건에서 뺀다")
            void usesDefaultsForMissingOrBlank(String query) throws Exception {
                // when
                ResultActions result = mockMvc.perform(get(URI.create("/api/consultations" + query)));

                // then
                result.andExpect(status().isOk());
                then(consultationService).should().search(new ConsultationSearchRequest(
                        null, 20, null, null, null, ConsultationSort.CONSULTED_AT_DESC));
            }
        }

        @Nested
        @DisplayName("파라미터가 잘못됐을 때")
        class WhenParameterIsInvalid {

            @ParameterizedTest
            @CsvSource({
                    "size,         0,          페이지 크기는 1~100이어야 합니다.",
                    "size,         101,        페이지 크기는 1~100이어야 합니다.",
                    "size,         a,          값의 형식이 올바르지 않습니다.",
                    "type,         ABC,        값의 형식이 올바르지 않습니다.",
                    "status,       ABC,        값의 형식이 올바르지 않습니다.",
                    "sort,         ABC,        값의 형식이 올바르지 않습니다.",
                    "customerName, 김\u0000수, 사용할 수 없는 문자가 포함되어 있습니다.",
            })
            @DisplayName("400과 해당 파라미터를 errors로 응답한다")
            void respondsWithViolation(String name, String value, String message) throws Exception {
                // when
                ResultActions result = mockMvc.perform(get("/api/consultations").param(name, value));

                // then
                expectOnlyViolation(result, name, message);
            }

            @Test
            @DisplayName("51자 검색어는 거부한다")
            void rejectsTooLongCustomerName() throws Exception {
                // when
                ResultActions result = mockMvc.perform(
                        get("/api/consultations").param("customerName", "가".repeat(51)));

                // then
                expectOnlyViolation(result, "customerName", "검색어는 50자 이하로 입력해 주세요.");
            }

            @Test
            @DisplayName("인코딩이 깨진 검색어는 400을 응답한다")
            void rejectsUndecodableParameter() throws Exception {
                // given
                given(consultationService.search(any()))
                        .willThrow(new InvalidParameterException("Parameter [customerName] with value [깨진검색어]"));

                // when
                ResultActions result = mockMvc.perform(get("/api/consultations"));

                // then
                result.andExpect(status().isBadRequest())
                        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.detail").value("요청 형식이 올바르지 않습니다."))
                        .andExpect(jsonPath("$.errors").doesNotExist());
            }

            private void expectOnlyViolation(ResultActions result, String field, String message) throws Exception {
                result.andExpect(status().isBadRequest())
                        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.detail").value("입력값이 올바르지 않습니다."))
                        .andExpect(jsonPath("$.instance").value("/api/consultations"))
                        .andExpect(jsonPath("$.errors.length()").value(1))
                        .andExpect(jsonPath("$.errors[0].field").value(field))
                        .andExpect(jsonPath("$.errors[0].message").value(message));
                then(consultationService).should(never()).search(any());
            }
        }
    }
}
