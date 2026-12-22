package com.consulthistory.consultation.mapper;

import com.consulthistory.consultation.domain.Consultation;
import com.consulthistory.consultation.dto.ConsultationCursor;
import com.consulthistory.consultation.dto.ConsultationSearchRequest;
import com.consulthistory.consultation.dto.ConsultationStatsPeriod;
import com.consulthistory.consultation.dto.ConsultationTypeCount;
import com.consulthistory.consultation.dto.ConsultationUpdateRequest;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface ConsultationMapper {

    // 같은 상담이 이미 있으면 저장하지 않고 빈 값을 돌려준다
    Optional<Consultation> insert(Consultation consultation);

    Optional<Consultation> findById(Long id);

    // 상담이 없거나 version이 다르면 저장하지 않고 빈 값을 돌려준다
    Optional<Consultation> update(@Param("id") Long id, @Param("request") ConsultationUpdateRequest request);

    // 다음 페이지가 있는지 알 수 있게 size보다 한 건 더 읽는다. content와 version은 읽지 않아 null이다
    List<Consultation> search(@Param("cursor") ConsultationCursor cursor,
                              @Param("request") ConsultationSearchRequest request);

    // 기간 안에 상담이 없는 유형은 결과에 없다
    List<ConsultationTypeCount> countByType(@Param("period") ConsultationStatsPeriod period);
}
