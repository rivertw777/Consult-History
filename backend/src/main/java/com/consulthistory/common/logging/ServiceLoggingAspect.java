package com.consulthistory.common.logging;

import com.consulthistory.common.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

@Slf4j
@Aspect
@Component
class ServiceLoggingAspect {

    @Around("within(com.consulthistory..service..*)")
    Object logServiceCall(ProceedingJoinPoint joinPoint) throws Throwable {
        // 요약 워커가 1초마다 작업을 찾는 호출은 요청 ID가 없다
        if (MDC.get("requestId") == null) {
            return joinPoint.proceed();
        }
        String method = joinPoint.getSignature().getDeclaringType().getSimpleName()
                + "." + joinPoint.getSignature().getName();
        long start = System.nanoTime();
        try {
            Object result = joinPoint.proceed();
            log.info("[{}] ok ({}ms)", method, elapsedMs(start));
            return result;
        } catch (BusinessException e) {
            log.info("[{}] rejected ({}ms): {} - {}", method, elapsedMs(start),
                    ((Enum<?>) e.getExceptionCase()).name(), e.getMessage());
            throw e;
        }
    }

    private static long elapsedMs(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}
