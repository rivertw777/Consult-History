package com.consulthistory.common.logging;

import com.consulthistory.PostgresTestConfig;
import com.consulthistory.consultation.mapper.ConsultationMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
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

    @Autowired
    private LoggingSystem loggingSystem;

    @MockitoSpyBean
    private ConsultationMapper consultationMapper;

    @Test
    @DisplayName("요청, 서비스, SQL 로그를 같은 요청 ID로 남긴다")
    void logsRequestServiceAndSqlWithSameRequestId(CapturedOutput output) throws Exception {
        // when
        ResultActions result = postConsultation();

        // then
        String requestId = result.andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("X-Request-Id");
        assertThat(output.getOut().lines().filter(line -> line.contains("[" + requestId + "]")))
                .anyMatch(line -> line.contains("▶ POST /api/consultations"))
                .anyMatch(line -> line.contains("[ConsultationService.create] ok"))
                .anyMatch(line -> line.contains("p6spy"))
                .anyMatch(line -> line.contains("◀ POST /api/consultations 201"));
        assertThat(output).contains("INSERT INTO consultation", "ON CONFLICT ON CONSTRAINT");
    }

    @Test
    @DisplayName("성공과 중복 거부 모두 고객 정보를 로그에 남기지 않는다")
    void neverLogsCustomerData(CapturedOutput output) throws Exception {
        // when
        postConsultation().andExpect(status().isCreated());
        postConsultation().andExpect(status().isConflict());

        // then
        assertThat(output).contains("rejected", "DUPLICATE_CONSULTATION")
                .doesNotContain("홍길동", "01099998888", "비밀 상담");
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

    @Test
    @DisplayName("로그 레벨을 DEBUG로 낮춰도 고객 정보를 남기지 않는다")
    void neverLogsCustomerDataAtDebugLevel(CapturedOutput output) throws Exception {
        // given
        loggingSystem.setLogLevel(LoggingSystem.ROOT_LOGGER_NAME, LogLevel.DEBUG);

        // when
        try {
            postConsultation().andExpect(status().isCreated());
        } finally {
            loggingSystem.setLogLevel(LoggingSystem.ROOT_LOGGER_NAME, LogLevel.INFO);
        }

        // then
        assertThat(output).contains("DEBUG").doesNotContain("홍길동", "01099998888", "비밀 상담");
    }

    private ResultActions postConsultation() throws Exception {
        return mockMvc.perform(post("/api/consultations?customerName=홍길동")
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY));
    }
}
