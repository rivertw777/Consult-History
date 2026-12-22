package com.consulthistory.summary.controller;

import com.consulthistory.summary.dto.SummaryJobResponse;
import com.consulthistory.summary.service.SummaryJobService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "AI 요약")
@RestController
// 없으면 JSON을 받지 않는 요청도 작업을 추가한 뒤 406으로 응답한다
@RequestMapping(path = "/api/consultations/{id}/summary-job", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
class SummaryJobController {

    private final SummaryJobService summaryJobService;

    @Operation(summary = "AI 요약 요청")
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    SummaryJobResponse request(@PathVariable Long id) {
        return summaryJobService.request(id);
    }

    @Operation(summary = "최근 AI 요약 작업 조회")
    @GetMapping
    SummaryJobResponse getLatest(@PathVariable Long id) {
        return summaryJobService.getLatest(id);
    }
}
