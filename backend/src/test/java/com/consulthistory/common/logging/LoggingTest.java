package com.consulthistory.common.logging;

import com.consulthistory.PostgresTestConfig;
import com.consulthistory.consultation.mapper.ConsultationMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(PostgresTestConfig.class)
@AutoConfigureMockMvc
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class LoggingTest {

    private static final String BODY = """
            {
              "customerName": "홍길동",
              "customerPhone": "01099998888",
              "type": "INQUIRY",
              "content": "비밀 상담",
              "consultedAt": "2026-12-01T10:30:00+09:00"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoSpyBean
    private ConsultationMapper consultationMapper;

    @Test
    @DisplayName("요청(쿼리 문자열 포함), 서비스, SQL(바인딩 값 포함) 로그를 같은 요청 ID로 남긴다")
    void logsRequestServiceAndSqlWithSameRequestId(CapturedOutput output) throws Exception {
        // when
        ResultActions result = postConsultation();

        // then
        String requestId = result.andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("X-Request-Id");
        assertThat(output.getOut().lines().filter(line -> line.contains("[" + requestId + "]")))
                .anyMatch(line -> line.contains("▶ POST /api/consultations?customerName="))
                .anyMatch(line -> line.contains("[ConsultationService.create] ok"))
                .anyMatch(line -> line.contains("p6spy") && line.contains("'홍길동'"))
                .anyMatch(line -> line.contains("◀ POST /api/consultations?customerName=") && line.contains(" 201 ("));
        assertThat(output).contains("INSERT INTO consultation", "ON CONFLICT ON CONSTRAINT");
    }

    @Test
    @DisplayName("중복 거부는 사유와 함께 rejected로 남긴다")
    void logsRejection(CapturedOutput output) throws Exception {
        // given
        postConsultation().andExpect(status().isCreated());

        // when
        ResultActions result = postConsultation();

        // then
        result.andExpect(status().isConflict());
        assertThat(output).contains("[ConsultationService.create] rejected", "DUPLICATE_CONSULTATION");
    }

    @Test
    @DisplayName("예상하지 못한 예외는 스택 트레이스와 함께 ERROR로 한 번만 남긴다")
    void logsUnexpectedExceptionOnce(CapturedOutput output) throws Exception {
        // given
        willThrow(new IllegalStateException("unexpected cause")).given(consultationMapper).insert(any());

        // when
        ResultActions result = postConsultation();

        // then
        result.andExpect(status().isInternalServerError());
        assertThat(output.getOut()).containsOnlyOnce("unexpected cause")
                .containsOnlyOnce("Unexpected error")
                .contains("ERROR", "at com.consulthistory.consultation.service.ConsultationService.create")
                .doesNotContain("[ConsultationService.create]");
    }

    private ResultActions postConsultation() throws Exception {
        return mockMvc.perform(post("/api/consultations?customerName=홍길동")
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY));
    }
}
