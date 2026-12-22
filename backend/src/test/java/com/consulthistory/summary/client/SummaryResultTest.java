package com.consulthistory.summary.client;

import com.consulthistory.summary.domain.SummaryCategory;
import com.consulthistory.summary.domain.SummaryProvider;
import com.consulthistory.summary.domain.SummarySentiment;
import com.consulthistory.summary.exception.SummaryFailedException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class SummaryResultTest {

    @Test
    @DisplayName("줄 안의 줄바꿈은 공백으로 바꾸고, 앞뒤 공백과 빈 줄은 뺀다")
    void normalizesLines() {
        assertThat(result(List.of(" 첫 줄\n이어짐 ", "", "  ", "둘째\u0000줄")).summary())
                .isEqualTo("첫 줄 이어짐\n둘째 줄");
    }

    @Test
    @DisplayName("3줄, 한 줄 150자까지 허용한다")
    void acceptsLimits() {
        String longest = "가".repeat(150);

        assertThat(result(List.of(longest, "둘", "셋")).summary()).isEqualTo(longest + "\n둘\n셋");
    }

    @ParameterizedTest
    @MethodSource("invalidLines")
    @DisplayName("줄이 없거나, 4줄 이상이거나, 한 줄이 150자를 넘으면 요약 실패 예외를 던진다")
    void rejectsInvalidLines(List<String> lines) {
        assertThat(catchThrowable(() -> result(lines))).isInstanceOf(SummaryFailedException.class);
    }

    static Stream<List<String>> invalidLines() {
        return Stream.of(List.of(), List.of(" ", "\n"), List.of("1", "2", "3", "4"), List.of("가".repeat(151)));
    }

    private static SummaryResult result(List<String> lines) {
        return SummaryResult.of(lines, SummaryCategory.ETC, SummarySentiment.NEUTRAL,
                SummaryProvider.MOCK, "mock");
    }
}
