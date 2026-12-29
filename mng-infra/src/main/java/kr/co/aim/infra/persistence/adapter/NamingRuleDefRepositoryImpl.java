package kr.co.aim.infra.persistence.adapter;

import kr.co.aim.domain.model.NamingRuleDef;
import kr.co.aim.domain.repository.NamingRuleDefRepository;
import kr.co.aim.infra.persistence.entity.NamingRuleDefEntity;
import kr.co.aim.infra.persistence.mapper.NamingRuleMapper;
import kr.co.aim.infra.persistence.springdatajpa.NamingRuleDefJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class NamingRuleDefRepositoryImpl implements NamingRuleDefRepository {

    private final NamingRuleDefJpaRepository jpaRepository;
    private final NamingRuleMapper mapper;

    @Override
    public Optional<NamingRuleDef> findByRuleNameAndUseFlag(String ruleName, String useFlag) {
        Optional<NamingRuleDefEntity> entityOptional = jpaRepository.findByRuleNameAndUseFlag(ruleName, useFlag);
        if (entityOptional.isPresent()) {
            return Optional.ofNullable(mapper.toDomain(entityOptional.get()));
        }
        return Optional.empty();
    }

    @Override
    public NamingRuleDef save(NamingRuleDef namingRuleDef) {
        NamingRuleDefEntity entity = mapper.toEntity(namingRuleDef);
        NamingRuleDefEntity saved = jpaRepository.save(entity);
        return mapper.toDomain(saved);
    }
}
