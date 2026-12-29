package kr.co.aim.domain.repository;

import kr.co.aim.domain.model.NamingRuleSerial;

import java.util.Optional;

public interface NamingRuleSerialRepository {

    Optional<NamingRuleSerial> findLockByRuleIdAndSerialKey(Long ruleId, String serialKey);

    NamingRuleSerial save(NamingRuleSerial namingRuleSerial);
}
