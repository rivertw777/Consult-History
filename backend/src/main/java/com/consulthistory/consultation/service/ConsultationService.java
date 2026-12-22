package com.consulthistory.consultation.service;

import com.consulthistory.common.dto.PageResponse;
import com.consulthistory.common.exception.BusinessException;
import com.consulthistory.consultation.domain.Consultation;
import com.consulthistory.consultation.dto.ConsultationCreateRequest;
import com.consulthistory.consultation.dto.ConsultationCursor;
import com.consulthistory.consultation.dto.ConsultationDetailResponse;
import com.consulthistory.consultation.dto.ConsultationListItemResponse;
import com.consulthistory.consultation.dto.ConsultationSearchRequest;
import com.consulthistory.consultation.dto.ConsultationStatsRequest;
import com.consulthistory.consultation.dto.ConsultationStatsResponse;
import com.consulthistory.consultation.dto.ConsultationUpdateRequest;
import com.consulthistory.consultation.exception.ConsultationExceptionCase;
import com.consulthistory.consultation.mapper.ConsultationMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Slf4j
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

    @Transactional(readOnly = true)
    public ConsultationDetailResponse get(Long id) {
        return ConsultationDetailResponse.from(getConsultation(id));
    }

    @Transactional(readOnly = true)
    public Consultation getConsultation(Long id) {
        return consultationMapper.findById(id)
                .orElseThrow(() -> new BusinessException(ConsultationExceptionCase.CONSULTATION_NOT_FOUND));
    }

    @Transactional
    public ConsultationDetailResponse update(Long id, ConsultationUpdateRequest request) {
        return updateRow(id, request)
                .map(ConsultationDetailResponse::from)
                .orElseThrow(() -> new BusinessException(consultationMapper.findById(id).isPresent()
                        ? ConsultationExceptionCase.STALE_CONSULTATION
                        : ConsultationExceptionCase.CONSULTATION_NOT_FOUND));
    }

    // UPDATE에는 ON CONFLICT가 없어 제약 위반 예외로 중복을 알 수 있다
    private Optional<Consultation> updateRow(Long id, ConsultationUpdateRequest request) {
        try {
            return consultationMapper.update(id, request);
        } catch (DuplicateKeyException e) {
            // 예외 메시지에 고객명과 연락처가 들어 있어 예외는 남기지 않는다
            log.warn("Consultation update violated a unique constraint for consultationId={}", id);
            throw new BusinessException(ConsultationExceptionCase.DUPLICATE_ON_UPDATE);
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<ConsultationListItemResponse> search(ConsultationSearchRequest request) {
        ConsultationCursor cursor = request.cursor() == null ? null : ConsultationCursor.decode(request.cursor());
        List<Consultation> found = consultationMapper.search(cursor, request);
        boolean hasNext = found.size() > request.size();
        List<Consultation> page = hasNext ? found.subList(0, request.size()) : found;
        return new PageResponse<>(
                page.stream().map(ConsultationListItemResponse::from).toList(),
                hasNext ? ConsultationCursor.from(page.getLast(), request.sort()).encode() : null);
    }

    @Transactional(readOnly = true)
    public ConsultationStatsResponse getStats(ConsultationStatsRequest request) {
        return ConsultationStatsResponse.from(consultationMapper.countByType(request.period()));
    }
}
