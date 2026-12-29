package kr.co.aim.infra.persistence.springdatajpa;

import jakarta.persistence.LockModeType;
import kr.co.aim.infra.persistence.entity.NamingRuleSerialEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface NamingRuleSerialJpaRepository extends JpaRepository<NamingRuleSerialEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<NamingRuleSerialEntity> findLockByRuleIdAndSerialKey(Long ruleId, String serialKey);
}
