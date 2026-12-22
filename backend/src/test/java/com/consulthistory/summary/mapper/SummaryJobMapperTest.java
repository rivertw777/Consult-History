package com.consulthistory.summary.mapper;

import com.consulthistory.PostgresTestConfig;
import com.consulthistory.summary.domain.SummaryFailureReason;
import com.consulthistory.summary.domain.SummaryJob;
import com.consulthistory.summary.domain.SummaryJobStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@MybatisTest
@Import(PostgresTestConfig.class)
class SummaryJobMapperTest {

    @Autowired
    private SummaryJobMapper summaryJobMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long consultationId;

    @BeforeEach
    void insertConsultation() {
        consultationId = insertConsultation("01012345678");
    }

    @Test
    @DisplayName("작업을 추가하면 대기 상태로 돌려주고, 최근 작업으로 조회된다")
    void insertsPendingJob() {
        // when
        SummaryJob job = summaryJobMapper.insert(consultationId).orElseThrow();

        // then
        assertThat(job.getConsultationId()).isEqualTo(consultationId);
        assertThat(job.getStatus()).isEqualTo(SummaryJobStatus.PENDING);
        assertThat(job.getAttempts()).isZero();
        assertThat(job.getCreatedAt()).isNotNull();
        assertThat(summaryJobMapper.findLatestByConsultationId(consultationId))
                .get().usingRecursiveComparison().isEqualTo(job);
    }

    @Test
    @DisplayName("없는 상담이면 추가하지 않는다")
    void doesNotInsertForMissingConsultation() {
        assertThat(summaryJobMapper.insert(-1L)).isEmpty();
        assertThat(summaryJobMapper.findLatestByConsultationId(-1L)).isEmpty();
    }

    @Test
    @DisplayName("대기 중이거나 처리 중인 작업이 있으면 추가하지 않고, 끝났으면 추가한다")
    void allowsOneActiveJob() {
        // given
        SummaryJob first = summaryJobMapper.insert(consultationId).orElseThrow();

        // when, then
        assertThat(summaryJobMapper.insert(consultationId)).isEmpty();
        SummaryJob claimed = summaryJobMapper.claimNext().orElseThrow();
        assertThat(summaryJobMapper.insert(consultationId)).isEmpty();
        summaryJobMapper.fail(claimed, SummaryFailureReason.INVALID_ANSWER);
        assertThat(summaryJobMapper.insert(consultationId)).get()
                .extracting(SummaryJob::getId).isNotEqualTo(first.getId());
    }

    @Test
    @DisplayName("오래된 작업부터 가져오고, 처리 중인 작업은 다시 가져오지 않는다")
    void claimsOldestJobOnce() {
        // given
        Long otherId = insertConsultation("01099998888");
        summaryJobMapper.insert(consultationId);
        summaryJobMapper.insert(otherId);

        // when
        SummaryJob first = summaryJobMapper.claimNext().orElseThrow();
        SummaryJob second = summaryJobMapper.claimNext().orElseThrow();

        // then
        assertThat(first.getConsultationId()).isEqualTo(consultationId);
        assertThat(first.getStatus()).isEqualTo(SummaryJobStatus.RUNNING);
        assertThat(first.getAttempts()).isEqualTo(1);
        assertThat(second.getConsultationId()).isEqualTo(otherId);
        assertThat(summaryJobMapper.claimNext()).isEmpty();
    }

    @Test
    @DisplayName("다시 시도할 작업은 정한 시간이 지나야 가져온다")
    void waitsUntilRetryTime() {
        // given
        summaryJobMapper.insert(consultationId);
        SummaryJob claimed = summaryJobMapper.claimNext().orElseThrow();

        // when
        int updated = summaryJobMapper.retry(claimed, SummaryFailureReason.RATE_LIMITED, 30);

        // then
        assertThat(updated).isEqualTo(1);
        assertThat(row()).containsEntry("status", "PENDING").containsEntry("failure_reason", "RATE_LIMITED");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT run_after = now() + interval '30 seconds' FROM summary_job", Boolean.class)).isTrue();
        assertThat(summaryJobMapper.claimNext()).isEmpty();
        jdbcTemplate.update("UPDATE summary_job SET run_after = now()");
        assertThat(summaryJobMapper.claimNext()).get().extracting(SummaryJob::getAttempts).isEqualTo(2);
    }

    @Test
    @DisplayName("2분 넘게 처리 중인 작업은 다시 가져오고, 이전 워커의 결과는 반영하지 않는다")
    void reclaimsStoppedJob() {
        // given
        summaryJobMapper.insert(consultationId);
        SummaryJob stale = summaryJobMapper.claimNext().orElseThrow();
        jdbcTemplate.update("UPDATE summary_job SET started_at = now() - interval '121 seconds'");

        // when
        SummaryJob reclaimed = summaryJobMapper.claimNext().orElseThrow();

        // then
        assertThat(reclaimed.getId()).isEqualTo(stale.getId());
        assertThat(summaryJobMapper.complete(stale)).isZero();
        assertThat(summaryJobMapper.retry(stale, SummaryFailureReason.CONNECTION, 5)).isZero();
        assertThat(summaryJobMapper.fail(stale, SummaryFailureReason.UNEXPECTED)).isZero();
        assertThat(summaryJobMapper.complete(reclaimed)).isEqualTo(1);
    }

    @Test
    @DisplayName("성공하면 이전 실패 원인을 지우고, 실패하면 원인을 남기며, 끝난 일시를 저장한다")
    void storesOutcome() {
        // given
        summaryJobMapper.insert(consultationId);
        summaryJobMapper.retry(summaryJobMapper.claimNext().orElseThrow(), SummaryFailureReason.CONNECTION, 0);

        // when, then
        summaryJobMapper.complete(summaryJobMapper.claimNext().orElseThrow());
        assertThat(row()).containsEntry("status", "SUCCEEDED").containsEntry("failure_reason", null);
        assertThat(row().get("finished_at")).isNotNull();

        summaryJobMapper.insert(consultationId);
        summaryJobMapper.fail(summaryJobMapper.claimNext().orElseThrow(), SummaryFailureReason.REQUEST_REJECTED);
        assertThat(row()).containsEntry("status", "FAILED").containsEntry("failure_reason", "REQUEST_REJECTED");
        assertThat(row().get("finished_at")).isNotNull();
    }

    private Map<String, Object> row() {
        return jdbcTemplate.queryForMap("SELECT * FROM summary_job ORDER BY id DESC LIMIT 1");
    }

    private Long insertConsultation(String phone) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO consultation (customer_name, customer_phone, type, content, consulted_at)
                VALUES ('김민수', ?, 'INQUIRY', '요금 문의', '2026-12-01T10:30:00+09:00') RETURNING id
                """, Long.class, phone);
    }
}
