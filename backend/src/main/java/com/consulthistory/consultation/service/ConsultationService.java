package com.consulthistory.consultation.service;

import com.consulthistory.common.exception.BusinessException;
import com.consulthistory.consultation.domain.Consultation;
import com.consulthistory.consultation.dto.ConsultationCreateRequest;
import com.consulthistory.consultation.dto.ConsultationDetailResponse;
import com.consulthistory.consultation.exception.ConsultationExceptionCase;
import com.consulthistory.consultation.mapper.ConsultationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ConsultationService {

    private final ConsultationMapper consultationMapper;

    @Transactional
    public ConsultationDetailResponse create(ConsultationCreateRequest request) {
        Consultation consultation = Consultation.create(
                request.customerName(), request.customerPhone(), request.type(),
                request.content(), request.consultedAt(), request.status());
        return consultationMapper.insert(consultation)
                .map(ConsultationDetailResponse::from)
                .orElseThrow(() -> new BusinessException(ConsultationExceptionCase.DUPLICATE_CONSULTATION));
    }
}
