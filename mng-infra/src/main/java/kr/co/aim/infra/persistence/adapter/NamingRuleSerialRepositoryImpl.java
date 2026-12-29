package kr.co.aim.infra.persistence.adapter;

import kr.co.aim.domain.model.NamingRuleSerial;
import kr.co.aim.domain.repository.NamingRuleSerialRepository;
import kr.co.aim.infra.persistence.entity.NamingRuleSerialEntity;
import kr.co.aim.infra.persistence.mapper.NamingRuleMapper;
import kr.co.aim.infra.persistence.springdatajpa.NamingRuleSerialJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class NamingRuleSerialRepositoryImpl implements NamingRuleSerialRepository {

    private final NamingRuleSerialJpaRepository jpaRepository;
    private final NamingRuleMapper mapper;

    @Override
    public Optional<NamingRuleSerial> findLockByRuleIdAndSerialKey(Long ruleId, String serialKey) {
        Optional<NamingRuleSerialEntity> entityOptional = jpaRepository.findLockByRuleIdAndSerialKey(ruleId, serialKey);
        if (entityOptional.isPresent()) {
            return Optional.ofNullable(mapper.toDomain(entityOptional.get()));
        }
        return Optional.empty();
    }

    @Override
    public NamingRuleSerial save(NamingRuleSerial namingRuleSerial) {
        NamingRuleSerialEntity entity = mapper.toEntity(namingRuleSerial);
        NamingRuleSerialEntity saved = jpaRepository.saveAndFlush(entity);
        return mapper.toDomain(saved);
    }
}
