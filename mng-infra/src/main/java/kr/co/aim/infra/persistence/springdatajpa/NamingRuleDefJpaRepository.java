package kr.co.aim.infra.persistence.springdatajpa;

import kr.co.aim.infra.persistence.entity.NamingRuleDefEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NamingRuleDefJpaRepository extends JpaRepository<NamingRuleDefEntity, Long> {

    Optional<NamingRuleDefEntity> findByRuleNameAndUseFlag(String ruleName, String useFlag);
}
