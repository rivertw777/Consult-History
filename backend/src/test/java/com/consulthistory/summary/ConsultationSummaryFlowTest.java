package com.consulthistory.summary;

import com.consulthistory.PostgresTestConfig;
import com.consulthistory.summary.client.SummaryClient;
import com.consulthistory.summary.domain.SummaryFailureReason;
import com.consulthistory.summary.exception.SummaryFailedException;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.sql.DataSource;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.times;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(PostgresTestConfig.class)
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class ConsultationSummaryFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    @MockitoSpyBean
    private SummaryClient summaryClient;

    private Long consultationId;
    private String path;

    @BeforeEach
    void insertConsultation() {
        consultationId = insertConsultation("01012345678");
        path = "/api/consultations/" + consultationId;
    }

    @AfterEach
    void deleteConsultation() {
        jdbcTemplate.update("DELETE FROM consultation");
    }

    @Test
    @DisplayName("설정이 없으면 Mock으로 요약하고, LLM을 호출하는 동안 DB 연결을 잡고 있지 않는다")
    void summarizesWithoutHoldingConnection() throws Exception {
        // given
        AtomicInteger connectionHeld = new AtomicInteger(-1);
        willAnswer(invocation -> {
            // 다른 워커가 작업을 찾느라 잠깐 쓰는 연결과 구분한다
            int lowest = Integer.MAX_VALUE;
            for (int i = 0; i < 20; i++) {
                lowest = Math.min(lowest, dataSource.unwrap(HikariDataSource.class)
                        .getHikariPoolMXBean().getActiveConnections());
                Thread.sleep(10);
            }
            connectionHeld.set(lowest);
            return invocation.callRealMethod();
        }).given(summaryClient).summarize(any());

        // when
        mockMvc.perform(post(path + "/summary-job")).andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING"));

        // then
        awaitJob("SUCCEEDED");
        assertThat(connectionHeld).hasValue(0);
        mockMvc.perform(get(path + "/summary")).andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").value("요금 문의"))
                .andExpect(jsonPath("$.model").value("mock"))
                .andExpect(jsonPath("$.contentChanged").value(false));
    }

    @Test
    @DisplayName("다시 요약하다 실패하면 작업이 실패로 끝나고 기존 요약을 유지한다")
    void keepsSummaryWhenLlmFails() throws Exception {
        // given
        mockMvc.perform(post(path + "/summary-job")).andExpect(status().isAccepted());
        awaitJob("SUCCEEDED");
        willThrow(new SummaryFailedException(SummaryFailureReason.UNFINISHED_ANSWER))
                .given(summaryClient).summarize(any());

        // when
        mockMvc.perform(post(path + "/summary-job")).andExpect(status().isAccepted());

        // then
        awaitJob("FAILED");
        mockMvc.perform(get(path + "/summary")).andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").value("요금 문의"));
    }

    @Test
    @DisplayName("같은 상담에 동시에 요청하면 작업 하나로 LLM을 한 번만 호출한다")
    void sharesJobBetweenConcurrentRequests() throws Exception {
        // given
        Callable<Integer> request = () -> mockMvc.perform(post(path + "/summary-job"))
                .andReturn().getResponse().getStatus();

        // when
        List<Integer> statuses;
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            statuses = executor.invokeAll(List.of(request, request, request, request)).stream()
                    .map(future -> future.resultNow()).toList();
        }

        // then
        assertThat(statuses).containsOnly(202);
        awaitJob("SUCCEEDED");
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM summary_job", Integer.class)).isEqualTo(1);
        then(summaryClient).should(times(1)).summarize(any());
    }

    @Test
    @DisplayName("여러 워커가 함께 처리해도 작업마다 요약을 한 번만 저장한다")
    void processesEachJobOnce() {
        // given
        LongStream.range(0, 7).forEach(i -> insertConsultation("0109999000" + i));

        // when
        jdbcTemplate.update("INSERT INTO summary_job (consultation_id) SELECT id FROM consultation");

        // then
        await().atMost(Duration.ofSeconds(15)).until(() -> jdbcTemplate.queryForObject(
                "SELECT count(*) FROM summary_job WHERE status = 'SUCCEEDED' AND attempts = 1", Integer.class) == 8);
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM consultation_summary", Integer.class))
                .isEqualTo(8);
    }

    @Test
    @DisplayName("워커의 로그에 작업 ID를 남기고, 작업을 찾는 쿼리는 남기지 않는다")
    void logsJobIdWithoutPollingNoise(CapturedOutput output) throws Exception {
        // when
        mockMvc.perform(post(path + "/summary-job")).andExpect(status().isAccepted());
        awaitJob("SUCCEEDED");

        // then
        Long jobId = jdbcTemplate.queryForObject("SELECT id FROM summary_job", Long.class);
        assertThat(output.getOut().lines().filter(line -> line.contains("[job-" + jobId + "]")))
                .anyMatch(line -> line.contains("[ConsultationService.getConsultation] ok"))
                .anyMatch(line -> line.contains("INSERT INTO consultation_summary"));
        assertThat(output).doesNotContain("SKIP LOCKED", "processNext");
    }

    private void awaitJob(String expected) {
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                mockMvc.perform(get(path + "/summary-job")).andExpect(jsonPath("$.status").value(expected)));
    }

    private Long insertConsultation(String phone) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO consultation (customer_name, customer_phone, type, content, consulted_at)
                VALUES ('김민수', ?, 'INQUIRY', '요금 문의', '2026-12-01T10:30:00+09:00') RETURNING id
                """, Long.class, phone);
    }
}
