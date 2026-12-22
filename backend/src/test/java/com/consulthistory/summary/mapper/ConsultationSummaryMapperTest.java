package com.consulthistory.summary.mapper;

import com.consulthistory.PostgresTestConfig;
import com.consulthistory.summary.domain.ConsultationSummary;
import com.consulthistory.summary.domain.SummaryCategory;
import com.consulthistory.summary.domain.SummaryProvider;
import com.consulthistory.summary.domain.SummarySentiment;
import org.apache.ibatis.session.SqlSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@MybatisTest
@Import(PostgresTestConfig.class)
class ConsultationSummaryMapperTest {

    private static final String CONTENT = "요금 문의\n로밍 안내";

    @Autowired
    private ConsultationSummaryMapper consultationSummaryMapper;

    @Autowired
    private SqlSession sqlSession;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long consultationId;

    @BeforeEach
    void insertConsultation() {
        consultationId = jdbcTemplate.queryForObject("""
                INSERT INTO consultation (customer_name, customer_phone, type, content, consulted_at)
                VALUES ('김민수', '01012345678', 'INQUIRY', ?, '2026-12-01T10:30:00+09:00') RETURNING id
                """, Long.class, CONTENT);
    }

    @Test
    @DisplayName("저장한 요약을 생성 일시와 함께 조회한다")
    void storesSummary() {
        // when
        consultationSummaryMapper.insert(summary("첫 요약"), CONTENT);

        // then
        ConsultationSummary stored = findLatest();
        assertThat(stored.getCreatedAt()).isNotNull();
        assertThat(stored.isContentChanged()).isFalse();
        assertThat(stored).usingRecursiveComparison().ignoringFields("createdAt").isEqualTo(summary("첫 요약"));
    }

    @Test
    @DisplayName("다시 요약하면 기존 요약을 두고 추가하며, 생성 일시가 같아도 나중에 저장한 요약을 조회한다")
    void addsSummaryAndFindsLatest() {
        // given
        consultationSummaryMapper.insert(summary("첫 요약"), "이전 내용");
        ConsultationSummary second = ConsultationSummary.create(consultationId, "새 요약",
                SummaryCategory.QUALITY, SummarySentiment.NEGATIVE, SummaryProvider.ANTHROPIC, "other");

        // when
        consultationSummaryMapper.insert(second, CONTENT);

        // then
        assertThat(findLatest()).usingRecursiveComparison().ignoringFields("createdAt").isEqualTo(second);
        assertThat(jdbcTemplate.queryForList(
                "SELECT summary FROM consultation_summary ORDER BY id", String.class))
                .containsExactly("첫 요약", "새 요약");
    }

    @Test
    @DisplayName("요약하는 동안 상담 내용이 바뀌었으면 내용이 바뀌었다고 알린다")
    void reportsContentChangedWhileSummarizing() {
        // when
        consultationSummaryMapper.insert(summary("요약"), "수정 전 내용");

        // then
        assertThat(findLatest().isContentChanged()).isTrue();
    }

    @Test
    @DisplayName("상담 내용이 바뀌었을 때만 내용이 바뀌었다고 알리고, 되돌리면 알리지 않는다")
    void reportsOnlyContentChange() {
        // given
        consultationSummaryMapper.insert(summary("요약"), CONTENT);

        // when, then
        jdbcTemplate.update("UPDATE consultation SET status = 'COMPLETED', version = version + 1");
        assertThat(isContentChanged()).isFalse();
        jdbcTemplate.update("UPDATE consultation SET content = '수정한 내용'");
        assertThat(isContentChanged()).isTrue();
        jdbcTemplate.update("UPDATE consultation SET content = ?", CONTENT);
        assertThat(isContentChanged()).isFalse();
    }

    @Test
    @DisplayName("요약이 없으면 빈 결과를 돌려준다")
    void returnsEmptyWhenSummaryIsMissing() {
        assertThat(consultationSummaryMapper.findLatestByConsultationId(consultationId)).isEmpty();
    }

    private boolean isContentChanged() {
        // 같은 트랜잭션에서 같은 조회를 반복하면 MyBatis가 캐시한 값을 돌려준다
        sqlSession.clearCache();
        return findLatest().isContentChanged();
    }

    private ConsultationSummary findLatest() {
        return consultationSummaryMapper.findLatestByConsultationId(consultationId).orElseThrow();
    }

    private ConsultationSummary summary(String text) {
        return ConsultationSummary.create(consultationId, text, SummaryCategory.BILLING, SummarySentiment.NEUTRAL,
                SummaryProvider.MOCK, "mock");
    }
}
