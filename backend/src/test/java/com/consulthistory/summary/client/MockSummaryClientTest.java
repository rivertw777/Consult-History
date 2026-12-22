package com.consulthistory.summary.client;

import com.consulthistory.summary.domain.SummaryCategory;
import com.consulthistory.summary.domain.SummaryProvider;
import com.consulthistory.summary.domain.SummarySentiment;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class MockSummaryClientTest {

    private final MockSummaryClient client = new MockSummaryClient(Duration.ZERO);

    @Test
    @DisplayName("빈 줄을 뺀 앞 3줄을 60자까지 잘라 요약으로 쓴다")
    void usesFirstThreeLines() {
        // when
        SummaryResult result = client.summarize("가".repeat(61) + "\n\n둘\n셋\n넷");

        // then
        assertThat(result.summary()).isEqualTo("가".repeat(60) + "\n둘\n셋");
        assertThat(result.provider()).isEqualTo(SummaryProvider.MOCK);
        assertThat(result.model()).isEqualTo("mock");
    }

    @Test
    @DisplayName("설정한 시간만큼 기다린 뒤 답한다")
    void waitsForConfiguredDelay() {
        // given
        MockSummaryClient slowClient = new MockSummaryClient(Duration.ofMillis(100));
        long start = System.nanoTime();

        // when
        slowClient.summarize("요금 문의");

        // then
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isGreaterThanOrEqualTo(Duration.ofMillis(100));
    }

    @ParameterizedTest
    @CsvSource({
            "요금이 비싸 해지하겠다고 항의함, CANCELLATION, NEGATIVE",
            "이중 청구를 환불받고 감사하다고 함, BILLING, POSITIVE",
            "통화 끊김을 문의함, QUALITY, NEUTRAL",
            "매장 위치를 문의함, ETC, NEUTRAL"
    })
    @DisplayName("내용에 있는 단어로 카테고리와 고객 감정을 정한다")
    void classifiesByKeyword(String content, SummaryCategory category, SummarySentiment sentiment) {
        // when
        SummaryResult result = client.summarize(content);

        // then
        assertThat(result.category()).isEqualTo(category);
        assertThat(result.sentiment()).isEqualTo(sentiment);
    }
}
