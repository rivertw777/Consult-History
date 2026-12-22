package com.consulthistory.common.exception;

import lombok.extern.slf4j.Slf4j;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.List;

@Slf4j
@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String INTERNAL_ERROR_MESSAGE = "일시적인 오류가 발생했습니다.";

    @ExceptionHandler
    ProblemDetail handleBusinessException(BusinessException ex, WebRequest request) {
        ExceptionCase exceptionCase = ex.getExceptionCase();
        return problem(exceptionCase.getStatus(), exceptionCase.getMessage(), request);
    }

    // 예외 메시지에 검색어(고객명)가 들어 있어 로그에 남기지 않는다
    @ExceptionHandler
    ProblemDetail handleUndecodableParameter(InvalidParameterException ex, WebRequest request) {
        return problem(HttpStatus.BAD_REQUEST, messageFor(HttpStatus.BAD_REQUEST), request);
    }

    @ExceptionHandler
    ProblemDetail handleUnexpectedException(Exception ex, WebRequest request) {
        log.error("Unexpected error", ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR_MESSAGE, request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = problem(status, "입력값이 올바르지 않습니다.", request);
        List<FieldViolation> errors = ex.getFieldErrors().stream()
                .map(error -> new FieldViolation(error.getField(),
                        error.isBindingFailure() ? "값의 형식이 올바르지 않습니다." : error.getDefaultMessage()))
                .toList();
        problem.setProperty("errors", errors);
        return super.handleExceptionInternal(ex, problem, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            log.error("Unexpected error", ex);
        }
        ProblemDetail problem = problem(status, messageFor(status), request);
        return super.handleExceptionInternal(ex, problem, headers, status, request);
    }

    private static ProblemDetail problem(HttpStatusCode status, String detail, WebRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setInstance(URI.create(((ServletWebRequest) request).getRequest().getRequestURI()));
        return problem;
    }

    private static String messageFor(HttpStatusCode status) {
        if (status.is5xxServerError()) {
            return INTERNAL_ERROR_MESSAGE;
        }
        return status.isSameCodeAs(HttpStatus.NOT_FOUND)
                ? "요청한 경로를 찾을 수 없습니다."
                : "요청 형식이 올바르지 않습니다.";
    }

    private record FieldViolation(String field, String message) {
    }
}
