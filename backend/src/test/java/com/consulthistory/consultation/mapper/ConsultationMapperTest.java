package com.consulthistory.consultation.mapper;

import com.consulthistory.consultation.domain.Consultation;
import com.consulthistory.consultation.domain.ConsultationStatus;
import com.consulthistory.consultation.domain.ConsultationType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

@MybatisTest
class ConsultationMapperTest {

    private static final String CONSULTED_AT = "2026-12-01T10:30:00+09:00";

    @Autowired
    private ConsultationMapper consultationMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Nested
    @MybatisTest
    @DisplayName("상담 저장")
    class Insert {

        @Test
        @DisplayName("저장한 행을 ID, 등록·수정 일시와 함께 돌려준다")
        void returnsStoredRow() {
            // given
            Consultation consultation = consultation("김민수", "01012345678", "COMPLAINT", CONSULTED_AT);

            // when
            Consultation stored = consultationMapper.insert(consultation).orElseThrow();

            // then
            assertThat(stored.getId()).isNotNull();
            assertThat(stored.getCreatedAt()).isNotNull().isEqualTo(stored.getUpdatedAt());
            assertThat(stored.getConsultedAt()).isEqualTo(consultation.getConsultedAt());
            assertThat(stored).usingRecursiveComparison()
                    .ignoringFields("id", "consultedAt", "createdAt", "updatedAt")
                    .isEqualTo(consultation);
        }

        @ParameterizedTest
        @CsvSource({"2026-12-01T10:30:00+09:00", "2026-12-01T01:30:00Z"})
        @DisplayName("같은 상담이 있으면 저장하지 않고 빈 결과를 돌려준다 (오프셋 표기가 달라도 같은 시각)")
        void returnsEmptyWhenSameConsultationExists(String consultedAt) {
            // given
            consultationMapper.insert(consultation("김민수", "01012345678", "COMPLAINT", CONSULTED_AT));

            // when
            Optional<Consultation> result =
                    consultationMapper.insert(consultation("김민수", "01012345678", "COMPLAINT", consultedAt));

            // then
            assertThat(result).isEmpty();
            assertThat(countRows()).isEqualTo(1);
        }

        @ParameterizedTest
        @CsvSource({
                "김민지, 01012345678, COMPLAINT, 2026-12-01T10:30:00+09:00",
                "김민수, 01012345679, COMPLAINT, 2026-12-01T10:30:00+09:00",
                "김민수, 01012345678, INQUIRY,   2026-12-01T10:30:00+09:00",
                "김민수, 01012345678, COMPLAINT, 2026-12-01T10:31:00+09:00",
        })
        @DisplayName("고객명, 연락처, 유형, 일시 중 하나라도 다르면 저장한다")
        void storesWhenAnyKeyFieldDiffers(String name, String phone, String type, String consultedAt) {
            // given
            consultationMapper.insert(consultation("김민수", "01012345678", "COMPLAINT", CONSULTED_AT));

            // when
            Optional<Consultation> result = consultationMapper.insert(consultation(name, phone, type, consultedAt));

            // then
            assertThat(result).isPresent();
        }

        @Test
        @DisplayName("DB 제약을 어겨도 예외 메시지에 고객 정보가 담기지 않는다")
        void hidesRowValuesInExceptionMessage() {
            // given
            Consultation invalid = consultation("김민수", "invalid", "COMPLAINT", CONSULTED_AT);

            // when
            Throwable thrown = catchThrowable(() -> consultationMapper.insert(invalid));

            // then
            assertThat(thrown).hasMessageContaining("consultation_customer_phone_check");
            assertThat(thrown).hasStackTraceContaining("PSQLException");
            assertThat(thrown.getMessage()).doesNotContain("김민수");
        }
    }

    @Nested
    @MybatisTest
    // 다른 스레드가 커밋한 행은 자동으로 롤백되지 않아, 테스트 후 삭제까지 커밋한다
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("같은 상담을 동시에 저장할 때")
    class ConcurrentInsert {

        @AfterEach
        void deleteCommittedRows() {
            jdbcTemplate.update("DELETE FROM consultation");
        }

        @Test
        @DisplayName("한 건만 저장된다")
        void storesOnlyOne() throws Exception {
            // given
            CyclicBarrier barrier = new CyclicBarrier(2);
            Callable<Optional<Consultation>> insert = () -> {
                barrier.await();
                return consultationMapper.insert(consultation("김민수", "01012345678", "COMPLAINT", CONSULTED_AT));
            };

            // when
            int stored = 0;
            try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
                for (Future<Optional<Consultation>> result : executor.invokeAll(List.of(insert, insert))) {
                    stored += result.get().isPresent() ? 1 : 0;
                }
            }

            // then
            assertThat(stored).isEqualTo(1);
            assertThat(countRows()).isEqualTo(1);
        }
    }

    private Integer countRows() {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM consultation", Integer.class);
    }

    private static Consultation consultation(String name, String phone, String type, String consultedAt) {
        return Consultation.create(name, phone, ConsultationType.valueOf(type), "요금 문의",
                OffsetDateTime.parse(consultedAt), ConsultationStatus.IN_PROGRESS);
    }
}
