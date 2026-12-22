package com.consulthistory.summary.controller;

import com.consulthistory.common.exception.BusinessException;
import com.consulthistory.summary.domain.SummaryCategory;
import com.consulthistory.summary.domain.SummarySentiment;
import com.consulthistory.summary.dto.ConsultationSummaryResponse;
import com.consulthistory.summary.exception.SummaryExceptionCase;
import com.consulthistory.summary.service.ConsultationSummaryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.OffsetDateTime;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ConsultationSummaryController.class)
class ConsultationSummaryControllerTest {

    private static final String PATH = "/api/consultations/1/summary";
    private static final ConsultationSummaryResponse RESPONSE = new ConsultationSummaryResponse(
            1L, "첫 줄\n둘째 줄", SummaryCategory.BILLING, SummarySentiment.NEGATIVE, "mock",
            OffsetDateTime.parse("2026-12-22T11:00:00+09:00"), true);
    private static final String BODY = """
            {
              "consultationId": 1,
              "summary": "첫 줄\\n둘째 줄",
              "category": "BILLING",
              "sentiment": "NEGATIVE",
              "model": "mock",
              "createdAt": "2026-12-22T11:00:00+09:00",
              "contentChanged": true
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ConsultationSummaryService consultationSummaryService;

    @Nested
    @DisplayName("요약 조회")
    class Get {

        @Test
        @DisplayName("200과 요약을 응답한다")
        void respondsWithSummary() throws Exception {
            // given
            given(consultationSummaryService.get(1L)).willReturn(RESPONSE);

            // when
            ResultActions result = mockMvc.perform(get(PATH));

            // then
            result.andExpect(status().isOk()).andExpect(content().json(BODY, JsonCompareMode.STRICT));
        }

        @Test
        @DisplayName("요약이 없으면 404를 응답한다")
        void respondsNotFound() throws Exception {
            // given
            given(consultationSummaryService.get(1L))
                    .willThrow(new BusinessException(SummaryExceptionCase.SUMMARY_NOT_FOUND));

            // when
            ResultActions result = mockMvc.perform(get(PATH));

            // then
            result.andExpect(status().isNotFound()).andExpect(content().json("""
                    {
                      "title": "Not Found",
                      "status": 404,
                      "detail": "아직 요약이 없습니다.",
                      "instance": "/api/consultations/1/summary"
                    }
                    """, JsonCompareMode.STRICT));
        }

        @ParameterizedTest
        @ValueSource(strings = {"abc", "99999999999999999999"})
        @DisplayName("ID가 숫자가 아니거나 범위를 벗어나면 400을 응답한다")
        void respondsBadRequestForInvalidId(String id) throws Exception {
            mockMvc.perform(get("/api/consultations/" + id + "/summary")).andExpect(status().isBadRequest());
        }
    }
}
