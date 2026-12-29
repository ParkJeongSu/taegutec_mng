package kr.co.aim.infra.persistence.mapper;

import kr.co.aim.domain.model.NamingRuleDef;
import kr.co.aim.domain.model.NamingRuleItem;
import kr.co.aim.domain.model.NamingRuleSerial;
import kr.co.aim.infra.persistence.entity.NamingRuleDefEntity;
import kr.co.aim.infra.persistence.entity.NamingRuleItemEntity;
import kr.co.aim.infra.persistence.entity.NamingRuleSerialEntity;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface NamingRuleMapper {

    NamingRuleDef toDomain(NamingRuleDefEntity entity);

    NamingRuleDefEntity toEntity(NamingRuleDef domain);

    NamingRuleItem toDomain(NamingRuleItemEntity entity);

    NamingRuleItemEntity toEntity(NamingRuleItem domain);

    NamingRuleSerial toDomain(NamingRuleSerialEntity entity);

    NamingRuleSerialEntity toEntity(NamingRuleSerial domain);
}
