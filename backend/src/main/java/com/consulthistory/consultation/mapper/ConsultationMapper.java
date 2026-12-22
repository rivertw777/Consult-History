package com.consulthistory.consultation.mapper;

import com.consulthistory.consultation.domain.Consultation;
import org.apache.ibatis.annotations.Mapper;

import java.util.Optional;

@Mapper
public interface ConsultationMapper {

    // 같은 상담이 이미 있으면 저장하지 않고 빈 값을 돌려준다
    Optional<Consultation> insert(Consultation consultation);
}
