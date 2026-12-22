package com.consulthistory.summary.service;

import com.consulthistory.common.exception.BusinessException;
import com.consulthistory.consultation.domain.Consultation;
import com.consulthistory.consultation.exception.ConsultationExceptionCase;
import com.consulthistory.consultation.service.ConsultationService;
import com.consulthistory.summary.client.SummaryClient;
import com.consulthistory.summary.client.SummaryResult;
import com.consulthistory.summary.domain.ConsultationSummary;
import com.consulthistory.summary.domain.SummaryFailureReason;
import com.consulthistory.summary.domain.SummaryJob;
import com.consulthistory.summary.dto.SummaryJobResponse;
import com.consulthistory.summary.exception.SummaryExceptionCase;
import com.consulthistory.summary.exception.SummaryFailedException;
import com.consulthistory.summary.mapper.ConsultationSummaryMapper;
import com.consulthistory.summary.mapper.SummaryJobMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class SummaryJobService {

    private final ConsultationService consultationService;
    private final SummaryClient summaryClient;
    private final SummaryJobMapper summaryJobMapper;
    private final ConsultationSummaryMapper consultationSummaryMapper;
    private final TransactionTemplate transactionTemplate;

    @Transactional
    public SummaryJobResponse request(Long consultationId) {
        return summaryJobMapper.insert(consultationId)
                .or(() -> summaryJobMapper.findLatestByConsultationId(consultationId))
                .map(SummaryJobResponse::from)
                .orElseThrow(() -> new BusinessException(ConsultationExceptionCase.CONSULTATION_NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public SummaryJobResponse getLatest(Long consultationId) {
        return summaryJobMapper.findLatestByConsultationId(consultationId)
                .map(SummaryJobResponse::from)
                .orElseThrow(() -> new BusinessException(SummaryExceptionCase.SUMMARY_JOB_NOT_FOUND));
    }

    // 트랜잭션을 걸면 LLM 응답을 기다리는 동안 DB 연결을 잡아 둔다
    public void processNext() {
        summaryJobMapper.claimNext().ifPresent(job -> {
            // 로그 패턴이 출력하는 요청 ID 자리에 작업 ID를 남긴다
            try (var ignored = MDC.putCloseable("requestId", "job-" + job.getId())) {
                process(job);
            }
        });
    }

    private void process(SummaryJob job) {
        if (job.isAbandoned()) {
            log.warn("Summary job gave up after its workers stopped repeatedly");
            summaryJobMapper.fail(job, SummaryFailureReason.ABANDONED);
            return;
        }
        try {
            summarize(job);
        } catch (SummaryFailedException e) {
            handleFailure(job, e);
        } catch (RuntimeException e) {
            log.error("Summary job failed unexpectedly", e);
            summaryJobMapper.fail(job, SummaryFailureReason.UNEXPECTED);
        }
    }

    private void summarize(SummaryJob job) {
        Consultation consultation = consultationService.getConsultation(job.getConsultationId());
        String content = consultation.getContent();
        SummaryResult result = summaryClient.summarize(
                PersonalInfoMasker.mask(content, consultation.getCustomerName()));
        ConsultationSummary summary = ConsultationSummary.create(
                job.getConsultationId(), result.summary(), result.category(), result.sentiment(),
                result.provider(), result.model());
        transactionTemplate.executeWithoutResult(status -> {
            if (summaryJobMapper.complete(job) == 1) {
                consultationSummaryMapper.insert(summary, content);
            } else {
                log.warn("Summary discarded because another worker took over the job");
            }
        });
    }

    private void handleFailure(SummaryJob job, SummaryFailedException e) {
        if (job.canRetry(e.getReason())) {
            Duration delay = job.retryDelay(e.getRetryAfter());
            log.warn("Summary attempt {} failed with reason={}, retrying in {}s",
                    job.getAttempts(), e.getReason(), delay.toSeconds());
            summaryJobMapper.retry(job, e.getReason(), delay.toSeconds());
        } else {
            log.warn("Summary job failed with reason={}", e.getReason());
            summaryJobMapper.fail(job, e.getReason());
        }
    }
}
