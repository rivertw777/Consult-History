package com.consulthistory.summary.client;

import com.consulthistory.summary.domain.SummaryCategory;
import com.consulthistory.summary.domain.SummaryFailureReason;
import com.consulthistory.summary.domain.SummaryProvider;
import com.consulthistory.summary.domain.SummarySentiment;
import com.consulthistory.summary.exception.SummaryFailedException;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Objects;

@Slf4j
public record SummaryResult(String summary, SummaryCategory category, SummarySentiment sentiment,
                            SummaryProvider provider, String model) {

    private static final int MAX_LINES = 3;
    private static final int MAX_LINE_LENGTH = 150;

    static SummaryResult of(List<String> summaryLines, SummaryCategory category, SummarySentiment sentiment,
                            SummaryProvider provider, String model) {
        if (summaryLines == null || category == null || sentiment == null) {
            log.warn("Summary result rejected because a field is missing");
            throw new SummaryFailedException(SummaryFailureReason.INVALID_ANSWER);
        }
        List<String> lines = summaryLines.stream()
                .filter(Objects::nonNull)
                // NUL 문자는 PostgreSQL에 저장할 수 없다
                .map(line -> line.replaceAll("[\\s\\x00]+", " ").strip())
                .filter(line -> !line.isEmpty())
                .toList();
        int longestLine = lines.stream().mapToInt(String::length).max().orElse(0);
        // 넘친 줄을 잘라 저장하면 중요한 내용이 빠졌는지 알 수 없다
        if (lines.isEmpty() || lines.size() > MAX_LINES || longestLine > MAX_LINE_LENGTH) {
            log.warn("Summary result rejected: lineCount={}, longestLine={}", lines.size(), longestLine);
            throw new SummaryFailedException(SummaryFailureReason.INVALID_ANSWER);
        }
        return new SummaryResult(String.join("\n", lines), category, sentiment, provider, model);
    }
}
