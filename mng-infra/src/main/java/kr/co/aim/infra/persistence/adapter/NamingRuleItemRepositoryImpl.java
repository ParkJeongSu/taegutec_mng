package kr.co.aim.infra.persistence.adapter;

import kr.co.aim.domain.model.NamingRuleItem;
import kr.co.aim.domain.repository.NamingRuleItemRepository;
import kr.co.aim.infra.persistence.entity.NamingRuleItemEntity;
import kr.co.aim.infra.persistence.mapper.NamingRuleMapper;
import kr.co.aim.infra.persistence.springdatajpa.NamingRuleItemJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class NamingRuleItemRepositoryImpl implements NamingRuleItemRepository {

    private final NamingRuleItemJpaRepository jpaRepository;
    private final NamingRuleMapper mapper;

    @Override
    public List<NamingRuleItem> findByRuleIdOrderBySeqAsc(Long ruleId) {
        List<NamingRuleItemEntity> entities = jpaRepository.findByRuleIdOrderBySeqAsc(ruleId);
        List<NamingRuleItem> result = new ArrayList<>();
        for (NamingRuleItemEntity entity : entities) {
            result.add(mapper.toDomain(entity));
        }
        return result;
    }

    @Override
    public NamingRuleItem save(NamingRuleItem namingRuleItem) {
        NamingRuleItemEntity entity = mapper.toEntity(namingRuleItem);
        NamingRuleItemEntity saved = jpaRepository.save(entity);
        return mapper.toDomain(saved);
    }
}
