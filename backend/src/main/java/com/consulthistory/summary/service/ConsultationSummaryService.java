package com.consulthistory.summary.service;

import com.consulthistory.common.exception.BusinessException;
import com.consulthistory.summary.dto.ConsultationSummaryResponse;
import com.consulthistory.summary.exception.SummaryExceptionCase;
import com.consulthistory.summary.mapper.ConsultationSummaryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ConsultationSummaryService {

    private final ConsultationSummaryMapper consultationSummaryMapper;

    @Transactional(readOnly = true)
    public ConsultationSummaryResponse get(Long consultationId) {
        return consultationSummaryMapper.findLatestByConsultationId(consultationId)
                .map(ConsultationSummaryResponse::from)
                .orElseThrow(() -> new BusinessException(SummaryExceptionCase.SUMMARY_NOT_FOUND));
    }
}
