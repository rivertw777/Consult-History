package com.consulthistory.summary.mapper;

import com.consulthistory.summary.domain.ConsultationSummary;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
public interface ConsultationSummaryMapper {

    // content는 요약에 쓴 상담 내용의 원문이다. 해시만 저장한다
    void insert(@Param("summary") ConsultationSummary summary, @Param("content") String content);

    Optional<ConsultationSummary> findLatestByConsultationId(Long consultationId);
}
