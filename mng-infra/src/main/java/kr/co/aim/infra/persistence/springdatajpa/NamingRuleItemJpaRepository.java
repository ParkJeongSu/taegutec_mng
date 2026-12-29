package kr.co.aim.infra.persistence.springdatajpa;

import kr.co.aim.infra.persistence.entity.NamingRuleItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NamingRuleItemJpaRepository extends JpaRepository<NamingRuleItemEntity, Long> {

    List<NamingRuleItemEntity> findByRuleIdOrderBySeqAsc(Long ruleId);
}
