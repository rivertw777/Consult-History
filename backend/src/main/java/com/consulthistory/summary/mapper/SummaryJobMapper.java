package com.consulthistory.summary.mapper;

import com.consulthistory.summary.domain.SummaryFailureReason;
import com.consulthistory.summary.domain.SummaryJob;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
public interface SummaryJobMapper {

    // 상담이 없거나 진행 중인 작업이 있으면 비어 있다
    Optional<SummaryJob> insert(Long consultationId);

    Optional<SummaryJob> findLatestByConsultationId(Long consultationId);

    Optional<SummaryJob> claimNext();

    // 아래 메서드는 다른 워커가 다시 가져간 작업이면 바꾸지 않고 0을 돌려준다
    int complete(SummaryJob job);

    int retry(@Param("job") SummaryJob job, @Param("reason") SummaryFailureReason reason,
              @Param("delaySeconds") long delaySeconds);

    int fail(@Param("job") SummaryJob job, @Param("reason") SummaryFailureReason reason);
}
