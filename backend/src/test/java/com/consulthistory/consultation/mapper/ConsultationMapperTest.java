package com.consulthistory.consultation.mapper;

import com.consulthistory.PostgresTestConfig;
import com.consulthistory.consultation.domain.Consultation;
import com.consulthistory.consultation.domain.ConsultationStatus;
import com.consulthistory.consultation.domain.ConsultationType;
import com.consulthistory.consultation.dto.ConsultationCursor;
import com.consulthistory.consultation.dto.ConsultationSearchRequest;
import com.consulthistory.consultation.dto.ConsultationSort;
import com.consulthistory.consultation.dto.ConsultationStatsPeriod;
import com.consulthistory.consultation.dto.ConsultationTypeCount;
import com.consulthistory.consultation.dto.ConsultationUpdateRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

@MybatisTest
@Import(PostgresTestConfig.class)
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
            assertThat(stored.getVersion()).isZero();
            assertThat(stored).usingRecursiveComparison()
                    .ignoringFields("id", "consultedAt", "createdAt", "updatedAt", "version")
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
    }

    @Nested
    @MybatisTest
    @DisplayName("상담 한 건 조회")
    class FindById {

        @Test
        @DisplayName("ID가 같은 상담을 상담 내용까지 모두 읽는다")
        void readsEveryColumn() {
            // given
            Consultation stored = consultationMapper.insert(
                    consultation("김민수", "01012345678", "COMPLAINT", CONSULTED_AT)).orElseThrow();
            consultationMapper.insert(consultation("이영희", "01012345678", "COMPLAINT", CONSULTED_AT));

            // when
            Optional<Consultation> result = consultationMapper.findById(stored.getId());

            // then
            assertThat(result).get().usingRecursiveComparison().isEqualTo(stored);
        }

        @Test
        @DisplayName("없는 ID면 빈 결과를 돌려준다")
        void returnsEmptyWhenMissing() {
            // when
            Optional<Consultation> result = consultationMapper.findById(0L);

            // then
            assertThat(result).isEmpty();
        }
    }

    @Nested
    @MybatisTest
    @DisplayName("상담 수정")
    class Update {

        @Test
        @DisplayName("입력 항목과 수정 일시를 바꾸고 버전을 1 올린 행을 돌려주며, 등록 일시는 그대로 둔다")
        void returnsUpdatedRow() {
            // given
            Long id = insertAt("COMPLAINT", "2026-12-01T11:00:00+09:00");
            Long other = insertAt("INQUIRY", "2026-12-01T11:00:00+09:00");

            // when
            Consultation updated = consultationMapper.update(id, new ConsultationUpdateRequest(
                    "이영희", "0212345678", ConsultationType.REQUEST, "해지 문의",
                    OffsetDateTime.parse("2026-12-01T09:00:00+09:00"), ConsultationStatus.COMPLETED, 0)).orElseThrow();

            // then
            assertThat(updated.getId()).isEqualTo(id);
            assertThat(updated.getCustomerName()).isEqualTo("이영희");
            assertThat(updated.getCustomerPhone()).isEqualTo("0212345678");
            assertThat(updated.getType()).isEqualTo(ConsultationType.REQUEST);
            assertThat(updated.getContent()).isEqualTo("해지 문의");
            assertThat(updated.getConsultedAt()).isEqualTo("2026-12-01T09:00:00+09:00");
            assertThat(updated.getStatus()).isEqualTo(ConsultationStatus.COMPLETED);
            assertThat(updated.getCreatedAt()).isEqualTo("2026-12-01T11:00:00+09:00");
            assertThat(updated.getUpdatedAt()).isAfter(updated.getCreatedAt());
            assertThat(updated.getVersion()).isEqualTo(1);
            assertThat(consultationMapper.findById(id)).get().usingRecursiveComparison().isEqualTo(updated);
            assertThat(consultationMapper.findById(other).orElseThrow().getVersion()).isZero();
        }

        @Test
        @DisplayName("바꾼 값이 없어도 저장하고, 완료한 상담을 처리중으로 되돌릴 수 있다")
        void savesUnchangedValuesAndReopens() {
            // given
            Long id = insertAt("COMPLAINT", CONSULTED_AT);

            // when
            consultationMapper.update(id, request("COMPLAINT", ConsultationStatus.COMPLETED, 0)).orElseThrow();
            consultationMapper.update(id, request("COMPLAINT", ConsultationStatus.COMPLETED, 1)).orElseThrow();
            Optional<Consultation> result =
                    consultationMapper.update(id, request("COMPLAINT", ConsultationStatus.IN_PROGRESS, 2));

            // then
            assertThat(result).get().extracting(Consultation::getStatus, Consultation::getVersion)
                    .containsExactly(ConsultationStatus.IN_PROGRESS, 3);
        }

        @ParameterizedTest
        @ValueSource(ints = {-1, 0, 2})
        @DisplayName("버전이 다르면 저장하지 않고 빈 결과를 돌려준다")
        void returnsEmptyWhenVersionDiffers(int version) {
            // given
            Long id = insertAt("COMPLAINT", CONSULTED_AT);
            Consultation current =
                    consultationMapper.update(id, request("COMPLAINT", ConsultationStatus.RECEIVED, 0)).orElseThrow();

            // when
            Optional<Consultation> result =
                    consultationMapper.update(id, request("INQUIRY", ConsultationStatus.COMPLETED, version));

            // then
            assertThat(result).isEmpty();
            assertThat(consultationMapper.findById(id)).get().usingRecursiveComparison().isEqualTo(current);
        }

        @Test
        @DisplayName("없는 ID면 빈 결과를 돌려준다")
        void returnsEmptyWhenMissing() {
            // when
            Optional<Consultation> result =
                    consultationMapper.update(0L, request("COMPLAINT", ConsultationStatus.COMPLETED, 0));

            // then
            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("다른 상담과 고객명, 연락처, 유형, 일시가 모두 같아지면 중복 예외를 던진다")
        void throwsWhenSameAsAnother() {
            // given
            insertAt("INQUIRY", CONSULTED_AT);
            Long id = insertAt("COMPLAINT", CONSULTED_AT);

            // when
            Throwable thrown = catchThrowable(
                    () -> consultationMapper.update(id, request("INQUIRY", ConsultationStatus.COMPLETED, 0)));

            // then
            assertThat(thrown).isInstanceOf(DuplicateKeyException.class);
        }

        private Long insertAt(String type, String createdAt) {
            Long id = consultationMapper.insert(consultation("김민수", "01012345678", type, CONSULTED_AT))
                    .orElseThrow().getId();
            jdbcTemplate.update("UPDATE consultation SET created_at = ?, updated_at = ? WHERE id = ?",
                    OffsetDateTime.parse(createdAt), OffsetDateTime.parse(createdAt), id);
            return id;
        }
    }

    @Nested
    @MybatisTest
    @DisplayName("상담 목록 조회")
    class Search {

        @Test
        @DisplayName("상담 일시 최신순으로 조회하고, 상담 내용은 읽지 않는다")
        void ordersByLatestWithoutContent() {
            // given
            Long older = insert("김민수", "INQUIRY", "2026-12-01T10:30:00+09:00");
            Long latest = insert("이영희", "INQUIRY", "2026-12-03T10:30:00+09:00");
            Long middle = insert("박철수", "INQUIRY", "2026-12-02T10:30:00+09:00");

            // when
            List<Consultation> result = search(null, 20, null, null, null);

            // then
            assertThat(result).extracting(Consultation::getId).containsExactly(latest, middle, older);
            assertThat(result.getFirst()).usingRecursiveComparison()
                    .ignoringFields("id", "consultedAt", "createdAt", "updatedAt", "content")
                    .isEqualTo(consultation("이영희", "01012345678", "INQUIRY", "2026-12-03T10:30:00+09:00"));
            assertThat(result.getFirst()).hasNoNullFieldsOrPropertiesExcept("content", "version");
            assertThat(result.getFirst().getContent()).isNull();
        }

        @Test
        @DisplayName("커서 다음 상담부터, 상담 일시가 같으면 ID 역순으로 이어서 조회한다")
        void continuesAfterCursor() {
            // given
            Long older = insert("가", "INQUIRY", "2026-12-01T10:29:00+09:00");
            Long first = insert("나", "INQUIRY", CONSULTED_AT);
            Long second = insert("다", "INQUIRY", CONSULTED_AT);
            insert("라", "INQUIRY", "2026-12-01T10:31:00+09:00");
            ConsultationCursor cursor = new ConsultationCursor(OffsetDateTime.parse(CONSULTED_AT), second);

            // when
            List<Consultation> result = search(cursor, 20, null, null, null);

            // then
            assertThat(result).extracting(Consultation::getId).containsExactly(first, older);
        }

        @ParameterizedTest
        @CsvSource({
                "CONSULTED_AT_DESC, 가라다나",
                "CONSULTED_AT_ASC,  나다라가",
                "CREATED_AT_DESC,   라다나가",
                "CREATED_AT_ASC,    가나다라",
        })
        @DisplayName("고른 일시와 방향으로 정렬하고, 커서로 한 건씩 이어 조회해도 순서가 같다")
        void ordersBySortAcrossPages(ConsultationSort sort, String expected) {
            // given
            insert("가", "INQUIRY", "2026-12-04T10:30:00+09:00", "2026-12-05T09:00:00+09:00");
            insert("나", "INQUIRY", CONSULTED_AT, "2026-12-06T09:00:00.123456+09:00");
            insert("다", "INQUIRY", CONSULTED_AT, "2026-12-06T09:00:00.123456+09:00");
            insert("라", "INQUIRY", "2026-12-03T10:30:00+09:00", "2026-12-07T09:00:00+09:00");
            ConsultationSearchRequest request = new ConsultationSearchRequest(null, 1, null, null, null, sort);

            // when
            StringBuilder names = new StringBuilder();
            List<Consultation> page = consultationMapper.search(null, request);
            while (!page.isEmpty() && names.length() < 10) {
                names.append(page.getFirst().getCustomerName());
                page = consultationMapper.search(ConsultationCursor.from(page.getFirst(), sort), request);
            }

            // then
            assertThat(names).hasToString(expected);
        }

        @Test
        @DisplayName("다음 페이지가 있는지 알 수 있게 한 건 더 조회한다")
        void readsOneMoreThanSize() {
            // given
            Stream.of("가", "나", "다", "라").forEach(name -> insert(name, "INQUIRY", CONSULTED_AT));

            // when
            List<Consultation> result = search(null, 2, null, null, null);

            // then
            assertThat(result).hasSize(3);
        }

        @ParameterizedTest
        @CsvSource({
                "         ,             ,      , 4",
                "COMPLAINT,             ,      , 2",
                "         , COMPLETED   ,      , 1",
                "         ,             , 김   , 2",
                "COMPLAINT, IN_PROGRESS , 민수 , 1",
                "INQUIRY  , IN_PROGRESS , 이   , 0",
                "         ,             , kIM  , 1",
                "         ,             , 민   , 2",
        })
        @DisplayName("지정한 조건에 모두 맞는 상담만 조회한다")
        void filtersByEveryGivenCondition(ConsultationType type, ConsultationStatus status, String name, int expected) {
            // given
            insert("김민수", "COMPLAINT", CONSULTED_AT);
            insert("김영희", "INQUIRY", CONSULTED_AT);
            insert("Kim", "ETC", CONSULTED_AT);
            consultationMapper.insert(Consultation.create("이민수", "01012345678", ConsultationType.COMPLAINT,
                    "요금 문의", OffsetDateTime.parse(CONSULTED_AT), ConsultationStatus.COMPLETED));

            // when
            List<Consultation> result = search(null, 20, type, status, name);

            // then
            assertThat(result).hasSize(expected);
        }

        @ParameterizedTest
        @ValueSource(strings = {"%", "_", "\\", "a%", "\\_", "a%_"})
        @DisplayName("검색어의 와일드카드와 역슬래시는 글자 그대로 찾는다")
        void searchesWildcardsLiterally(String keyword) {
            // given
            insert("김민수", "INQUIRY", CONSULTED_AT);
            insert("abc", "INQUIRY", CONSULTED_AT);
            Long matched = insert("x" + keyword + "y", "INQUIRY", CONSULTED_AT);

            // when
            List<Consultation> result = search(null, 20, null, null, keyword);

            // then
            assertThat(result).extracting(Consultation::getId).containsExactly(matched);
        }

        private Long insert(String name, String type, String consultedAt) {
            return consultationMapper.insert(consultation(name, "01012345678", type, consultedAt))
                    .orElseThrow().getId();
        }

        private void insert(String name, String type, String consultedAt, String createdAt) {
            jdbcTemplate.update("UPDATE consultation SET created_at = ? WHERE id = ?",
                    OffsetDateTime.parse(createdAt), insert(name, type, consultedAt));
        }

        private List<Consultation> search(ConsultationCursor cursor, int size, ConsultationType type,
                                          ConsultationStatus status, String customerName) {
            return consultationMapper.search(
                    cursor, new ConsultationSearchRequest(null, size, type, status, customerName, null));
        }
    }

    @Nested
    @MybatisTest
    @DisplayName("유형별 건수 집계")
    class CountByType {

        private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

        private final OffsetDateTime todayStart = LocalDate.now(SEOUL).atStartOfDay(SEOUL).toOffsetDateTime();

        @Test
        @DisplayName("전체 기간의 건수는 등록한 날과 상관없이, 오늘 건수는 상담 일시가 아닌 등록 일시로 센다")
        void countsTotalAndToday() {
            // given
            insert("가", "INQUIRY", todayStart.minusDays(1), todayStart.plusHours(1));
            insert("나", "INQUIRY", todayStart.minusDays(1), todayStart.minusDays(1));
            insert("다", "COMPLAINT", todayStart, todayStart.minusDays(30));

            // when
            List<ConsultationTypeCount> result = consultationMapper.countByType(ConsultationStatsPeriod.ALL);

            // then
            assertThat(result).containsExactlyInAnyOrder(
                    new ConsultationTypeCount(ConsultationType.INQUIRY, 2, 1),
                    new ConsultationTypeCount(ConsultationType.COMPLAINT, 1, 0));
        }

        @ParameterizedTest
        @ValueSource(strings = {"Asia/Seoul", "UTC", "America/Los_Angeles"})
        @DisplayName("DB 세션 타임존과 상관없이 한국 시간 0시부터 다음 날 0시 전까지를 오늘로 센다")
        void countsTodayInSeoulTime(String sessionTimeZone) {
            // given
            insert("가", "INQUIRY", todayStart, todayStart.minusSeconds(1));
            insert("나", "COMPLAINT", todayStart, todayStart);
            insert("다", "REQUEST", todayStart, todayStart.plusDays(1).minusSeconds(1));
            insert("라", "ETC", todayStart, todayStart.plusDays(1));
            jdbcTemplate.execute("SET LOCAL TIME ZONE '" + sessionTimeZone + "'");

            // when
            List<ConsultationTypeCount> result = consultationMapper.countByType(ConsultationStatsPeriod.ALL);

            // then
            assertThat(result).containsExactlyInAnyOrder(
                    new ConsultationTypeCount(ConsultationType.INQUIRY, 1, 0),
                    new ConsultationTypeCount(ConsultationType.COMPLAINT, 1, 1),
                    new ConsultationTypeCount(ConsultationType.REQUEST, 1, 1),
                    new ConsultationTypeCount(ConsultationType.ETC, 1, 0));
        }

        @Test
        @DisplayName("상담이 없으면 빈 결과를 돌려준다")
        void returnsEmptyWithoutConsultations() {
            // when
            List<ConsultationTypeCount> result = consultationMapper.countByType(ConsultationStatsPeriod.ALL);

            // then
            assertThat(result).isEmpty();
        }

        @ParameterizedTest
        @CsvSource({"TODAY, 0", "LAST_7_DAYS, 6", "LAST_30_DAYS, 29", "LAST_365_DAYS, 364"})
        @DisplayName("기간의 첫날 0시(한국 시간)부터 세고, 오늘 건수는 기간과 상관없이 센다")
        void countsFromFirstDayOfPeriod(ConsultationStatsPeriod period, int daysBeforeToday) {
            // given
            OffsetDateTime periodStart = todayStart.minusDays(daysBeforeToday);
            insert("가", "INQUIRY", todayStart, todayStart);
            insert("나", "COMPLAINT", todayStart, periodStart);
            insert("다", "REQUEST", todayStart, periodStart.minusSeconds(1));
            jdbcTemplate.execute("SET LOCAL TIME ZONE 'America/Los_Angeles'");

            // when
            List<ConsultationTypeCount> result = consultationMapper.countByType(period);

            // then
            assertThat(result).containsExactlyInAnyOrder(
                    new ConsultationTypeCount(ConsultationType.INQUIRY, 1, 1),
                    new ConsultationTypeCount(ConsultationType.COMPLAINT, 1, daysBeforeToday == 0 ? 1 : 0));
        }

        private void insert(String name, String type, OffsetDateTime consultedAt, OffsetDateTime createdAt) {
            Long id = consultationMapper.insert(consultation(name, "01012345678", type, consultedAt.toString()))
                    .orElseThrow().getId();
            jdbcTemplate.update("UPDATE consultation SET created_at = ? WHERE id = ?", createdAt, id);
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

    @Nested
    @MybatisTest
    // 다른 스레드가 커밋한 행은 자동으로 롤백되지 않아, 테스트 후 삭제까지 커밋한다
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("같은 버전으로 동시에 수정할 때")
    class ConcurrentUpdate {

        @AfterEach
        void deleteCommittedRows() {
            jdbcTemplate.update("DELETE FROM consultation");
        }

        @Test
        @DisplayName("한 요청만 저장된다")
        void updatesOnlyOnce() throws Exception {
            // given
            Long id = consultationMapper.insert(consultation("김민수", "01012345678", "COMPLAINT", CONSULTED_AT))
                    .orElseThrow().getId();
            CyclicBarrier barrier = new CyclicBarrier(2);
            Callable<Optional<Consultation>> update = () -> {
                barrier.await();
                return consultationMapper.update(id, request("COMPLAINT", ConsultationStatus.COMPLETED, 0));
            };

            // when
            int updated = 0;
            try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
                for (Future<Optional<Consultation>> result : executor.invokeAll(List.of(update, update))) {
                    updated += result.get().isPresent() ? 1 : 0;
                }
            }

            // then
            assertThat(updated).isEqualTo(1);
            assertThat(consultationMapper.findById(id).orElseThrow().getVersion()).isEqualTo(1);
        }
    }

    private Integer countRows() {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM consultation", Integer.class);
    }

    private static ConsultationUpdateRequest request(String type, ConsultationStatus status, int version) {
        return new ConsultationUpdateRequest("김민수", "01012345678", ConsultationType.valueOf(type), "요금 문의",
                OffsetDateTime.parse(CONSULTED_AT), status, version);
    }

    private static Consultation consultation(String name, String phone, String type, String consultedAt) {
        return Consultation.create(name, phone, ConsultationType.valueOf(type), "요금 문의",
                OffsetDateTime.parse(consultedAt), ConsultationStatus.IN_PROGRESS);
    }
}
