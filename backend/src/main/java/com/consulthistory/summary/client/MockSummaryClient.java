package com.consulthistory.summary.client;

import com.consulthistory.summary.domain.SummaryCategory;
import com.consulthistory.summary.domain.SummaryProvider;
import com.consulthistory.summary.domain.SummarySentiment;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;

@Component
@ConditionalOnProperty(name = "summary.client", havingValue = "mock")
class MockSummaryClient implements SummaryClient {

    private static final int LINE_LENGTH = 60;

    private final Duration delay;

    MockSummaryClient(@Value("${summary.mock-delay}") Duration delay) {
        this.delay = delay;
    }

    @Override
    public SummaryResult summarize(String content) {
        waitLikeRealCall();
        List<String> lines = content.lines()
                .map(String::strip)
                .filter(line -> !line.isEmpty())
                .limit(3)
                .map(MockSummaryClient::shorten)
                .toList();
        return SummaryResult.of(lines, categoryOf(content), sentimentOf(content),
                SummaryProvider.MOCK, "mock");
    }

    private void waitLikeRealCall() {
        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Mock summary was interrupted", e);
        }
    }

    private static String shorten(String line) {
        return line.codePointCount(0, line.length()) <= LINE_LENGTH
                ? line
                : line.substring(0, line.offsetByCodePoints(0, LINE_LENGTH));
    }

    private static SummaryCategory categoryOf(String content) {
        if (containsAny(content, "해지")) {
            return SummaryCategory.CANCELLATION;
        }
        if (containsAny(content, "요금", "청구")) {
            return SummaryCategory.BILLING;
        }
        return containsAny(content, "끊김", "속도", "고장") ? SummaryCategory.QUALITY : SummaryCategory.ETC;
    }

    private static SummarySentiment sentimentOf(String content) {
        if (containsAny(content, "불만", "항의")) {
            return SummarySentiment.NEGATIVE;
        }
        return containsAny(content, "감사", "만족") ? SummarySentiment.POSITIVE : SummarySentiment.NEUTRAL;
    }

    private static boolean containsAny(String content, String... words) {
        return Stream.of(words).anyMatch(content::contains);
    }
}
