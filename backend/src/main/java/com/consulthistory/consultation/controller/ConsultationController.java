package com.consulthistory.consultation.controller;

import com.consulthistory.consultation.dto.ConsultationCreateRequest;
import com.consulthistory.consultation.dto.ConsultationDetailResponse;
import com.consulthistory.consultation.service.ConsultationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PostMapping;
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
    @ApiResponse(responseCode = "201", description = "등록됨")
    @ApiResponse(responseCode = "400", description = "검증 실패 또는 잘못된 요청 형식",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "같은 상담이 이미 있음",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ConsultationDetailResponse create(@Valid @RequestBody ConsultationCreateRequest request) {
        return consultationService.create(request);
    }
}
