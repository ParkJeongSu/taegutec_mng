package kr.co.aim.domain.repository;

import kr.co.aim.domain.model.NamingRuleDef;

import java.util.Optional;

public interface NamingRuleDefRepository {

    Optional<NamingRuleDef> findByRuleNameAndUseFlag(String ruleName, String useFlag);

    NamingRuleDef save(NamingRuleDef namingRuleDef);
}
