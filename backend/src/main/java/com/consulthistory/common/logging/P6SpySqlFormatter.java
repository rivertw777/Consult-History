package com.consulthistory.common.logging;

import com.p6spy.engine.spy.appender.MessageFormattingStrategy;

import java.util.regex.Pattern;

// 바인딩 값에 고객 정보가 있어 ?가 그대로인 SQL만 남긴다
public class P6SpySqlFormatter implements MessageFormattingStrategy {

    private static final Pattern CLAUSE = Pattern.compile(
            "\\s+(?i)(FROM|WHERE|AND|OR|ORDER BY|GROUP BY|LIMIT|SET|VALUES|ON CONFLICT|RETURNING)\\b");

    @Override
    public String formatMessage(int connectionId, String now, long elapsed, String category,
                                String prepared, String sql, String url) {
        if (prepared == null || prepared.isBlank()) {
            return "";
        }
        String oneLine = prepared.strip().replaceAll("\\s+", " ");
        return elapsed + "ms\n    " + CLAUSE.matcher(oneLine).replaceAll("\n    $1");
    }
}
