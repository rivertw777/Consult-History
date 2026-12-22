package com.consulthistory.common.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.boot.ansi.AnsiColor;
import org.springframework.boot.ansi.AnsiOutput;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Slf4j
// 다른 필터가 거부한 요청도 남기도록 먼저 실행한다
@Order(0)
@Component
class RequestLoggingFilter extends OncePerRequestFilter {

    private static final String REQUEST_ID = "requestId";

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String requestId = UUID.randomUUID().toString().substring(0, 8);
        // 검색 조건에 고객명이 들어 있어 쿼리 문자열은 남기지 않는다
        String target = request.getMethod() + " " + request.getRequestURI();
        MDC.put(REQUEST_ID, requestId);
        response.setHeader("X-Request-Id", requestId);
        long start = System.nanoTime();
        log.info("▶ {}", target);
        // 예외가 필터까지 올라오면 응답 상태가 아직 200이다
        int status = HttpStatus.INTERNAL_SERVER_ERROR.value();
        try {
            chain.doFilter(request, response);
            status = response.getStatus();
        } finally {
            log.info("◀ {} {} ({}ms)", target, coloredStatus(status), (System.nanoTime() - start) / 1_000_000);
            MDC.remove(REQUEST_ID);
        }
    }

    private static String coloredStatus(int code) {
        HttpStatus status = HttpStatus.resolve(code);
        String text = status == null ? String.valueOf(code) : code + " " + status.getReasonPhrase();
        AnsiColor color = code >= 500 ? AnsiColor.RED : code >= 400 ? AnsiColor.YELLOW : AnsiColor.GREEN;
        return AnsiOutput.toString(color, text, AnsiColor.DEFAULT);
    }
}
