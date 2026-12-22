package com.consulthistory.common.exception;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.util.UriUtils;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;

// DispatcherServlet은 인코딩이 깨진 URI에서 예외 처리기를 거치지 않고 실패한다
@Component
class MalformedUriFilter extends OncePerRequestFilter {

    private final HandlerExceptionResolver exceptionResolver;

    MalformedUriFilter(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {
        this.exceptionResolver = exceptionResolver;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (isMalformed(request.getRequestURI())) {
            exceptionResolver.resolveException(
                    withEncodedUri(request), response, null, new ResponseStatusException(HttpStatus.BAD_REQUEST));
            return;
        }
        chain.doFilter(request, response);
    }

    private static HttpServletRequest withEncodedUri(HttpServletRequest request) {
        String uri = UriUtils.encodePath(request.getRequestURI(), StandardCharsets.UTF_8);
        return new HttpServletRequestWrapper(request) {
            @Override
            public String getRequestURI() {
                return uri;
            }
        };
    }

    private static boolean isMalformed(String uri) {
        try {
            URI.create(uri);
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }
}
