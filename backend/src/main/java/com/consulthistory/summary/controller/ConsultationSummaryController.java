package com.consulthistory.summary.controller;

import com.consulthistory.summary.dto.ConsultationSummaryResponse;
import com.consulthistory.summary.service.ConsultationSummaryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "AI 요약")
@RestController
@RequestMapping("/api/consultations/{id}/summary")
@RequiredArgsConstructor
class ConsultationSummaryController {

    private final ConsultationSummaryService consultationSummaryService;

    @Operation(summary = "AI 요약 조회")
    @GetMapping
    ConsultationSummaryResponse get(@PathVariable Long id) {
        return consultationSummaryService.get(id);
    }
}
