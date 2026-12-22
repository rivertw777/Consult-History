package com.consulthistory.consultation.controller;

import com.consulthistory.common.dto.PageResponse;
import com.consulthistory.consultation.dto.ConsultationCreateRequest;
import com.consulthistory.consultation.dto.ConsultationDetailResponse;
import com.consulthistory.consultation.dto.ConsultationListItemResponse;
import com.consulthistory.consultation.dto.ConsultationSearchRequest;
import com.consulthistory.consultation.dto.ConsultationStatsRequest;
import com.consulthistory.consultation.dto.ConsultationStatsResponse;
import com.consulthistory.consultation.dto.ConsultationUpdateRequest;
import com.consulthistory.consultation.service.ConsultationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "상담 이력")
@RestController
// 없으면 JSON을 받지 않는 요청도 저장까지 끝낸 뒤 406으로 응답한다
@RequestMapping(path = "/api/consultations", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
class ConsultationController {

    private final ConsultationService consultationService;

    @Operation(summary = "상담 이력 등록")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ConsultationDetailResponse create(@Valid @RequestBody ConsultationCreateRequest request) {
        return consultationService.create(request);
    }

    @Operation(summary = "상담 이력 목록 조회")
    @GetMapping
    PageResponse<ConsultationListItemResponse> search(
            @Valid @ModelAttribute @ParameterObject ConsultationSearchRequest request) {
        return consultationService.search(request);
    }

    @Operation(summary = "상담 통계 요약 조회")
    @GetMapping("/stats")
    ConsultationStatsResponse getStats(@ModelAttribute @ParameterObject ConsultationStatsRequest request) {
        return consultationService.getStats(request);
    }

    @Operation(summary = "상담 이력 상세 조회")
    @GetMapping("/{id}")
    ConsultationDetailResponse get(@PathVariable Long id) {
        return consultationService.get(id);
    }

    @Operation(summary = "상담 이력 수정")
    @PutMapping("/{id}")
    ConsultationDetailResponse update(@PathVariable Long id, @Valid @RequestBody ConsultationUpdateRequest request) {
        return consultationService.update(id, request);
    }
}
