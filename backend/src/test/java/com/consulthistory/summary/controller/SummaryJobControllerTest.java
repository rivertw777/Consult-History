package com.consulthistory.summary.controller;

import com.consulthistory.common.exception.BusinessException;
import com.consulthistory.consultation.exception.ConsultationExceptionCase;
import com.consulthistory.summary.domain.SummaryJobStatus;
import com.consulthistory.summary.dto.SummaryJobResponse;
import com.consulthistory.summary.exception.SummaryExceptionCase;
import com.consulthistory.summary.service.SummaryJobService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.OffsetDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SummaryJobController.class)
class SummaryJobControllerTest {

    private static final String PATH = "/api/consultations/1/summary-job";
    private static final SummaryJobResponse RESPONSE = new SummaryJobResponse(
            10L, 1L, SummaryJobStatus.PENDING, OffsetDateTime.parse("2026-12-22T11:00:00+09:00"));
    private static final String BODY = """
            {
              "id": 10,
              "consultationId": 1,
              "status": "PENDING",
              "createdAt": "2026-12-22T11:00:00+09:00"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SummaryJobService summaryJobService;

    @Nested
    @DisplayName("요약 요청")
    class Request {

        @Test
        @DisplayName("202와 작업을 응답한다")
        void respondsWithJob() throws Exception {
            // given
            given(summaryJobService.request(1L)).willReturn(RESPONSE);

            // when
            ResultActions result = mockMvc.perform(post(PATH));

            // then
            result.andExpect(status().isAccepted()).andExpect(content().json(BODY, JsonCompareMode.STRICT));
        }

        @Test
        @DisplayName("없는 상담이면 404를 응답한다")
        void respondsNotFound() throws Exception {
            // given
            given(summaryJobService.request(1L))
                    .willThrow(new BusinessException(ConsultationExceptionCase.CONSULTATION_NOT_FOUND));

            // when
            ResultActions result = mockMvc.perform(post(PATH));

            // then
            result.andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("JSON을 받지 않는 요청은 작업을 추가하지 않고 406을 응답한다")
        void respondsNotAcceptableWithoutRequesting() throws Exception {
            // when
            ResultActions result = mockMvc.perform(post(PATH).accept(MediaType.APPLICATION_XML));

            // then
            result.andExpect(status().isNotAcceptable());
            then(summaryJobService).should(never()).request(any());
        }

        @ParameterizedTest
        @ValueSource(strings = {"abc", "99999999999999999999"})
        @DisplayName("ID가 숫자가 아니거나 범위를 벗어나면 400을 응답한다")
        void respondsBadRequestForInvalidId(String id) throws Exception {
            mockMvc.perform(post("/api/consultations/" + id + "/summary-job")).andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("최근 작업 조회")
    class GetLatest {

        @Test
        @DisplayName("200과 작업을 응답한다")
        void respondsWithJob() throws Exception {
            // given
            given(summaryJobService.getLatest(1L)).willReturn(RESPONSE);

            // when
            ResultActions result = mockMvc.perform(get(PATH));

            // then
            result.andExpect(status().isOk()).andExpect(content().json(BODY, JsonCompareMode.STRICT));
        }

        @Test
        @DisplayName("요청한 적이 없으면 404를 응답한다")
        void respondsNotFound() throws Exception {
            // given
            given(summaryJobService.getLatest(1L))
                    .willThrow(new BusinessException(SummaryExceptionCase.SUMMARY_JOB_NOT_FOUND));

            // when
            ResultActions result = mockMvc.perform(get(PATH));

            // then
            result.andExpect(status().isNotFound()).andExpect(content().json("""
                    {
                      "title": "Not Found",
                      "status": 404,
                      "detail": "요약을 요청한 적이 없습니다.",
                      "instance": "/api/consultations/1/summary-job"
                    }
                    """, JsonCompareMode.STRICT));
        }

        @ParameterizedTest
        @ValueSource(strings = {"abc", "99999999999999999999"})
        @DisplayName("ID가 숫자가 아니거나 범위를 벗어나면 400을 응답한다")
        void respondsBadRequestForInvalidId(String id) throws Exception {
            mockMvc.perform(get("/api/consultations/" + id + "/summary-job")).andExpect(status().isBadRequest());
        }
    }
}
