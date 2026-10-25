package com.rcmclaim.intake.mapper;

import com.rcmclaim.intake.domain.ClaimEntity;
import com.rcmclaim.intake.dto.ClaimDetailResponse;
import com.rcmclaim.intake.dto.ClaimSummaryResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ClaimEntityMapper {

    ClaimSummaryResponse toSummary(ClaimEntity entity);

    @Mapping(target = "rawClaimJson", source = "rawJson")
    ClaimDetailResponse toDetail(ClaimEntity entity);
}
