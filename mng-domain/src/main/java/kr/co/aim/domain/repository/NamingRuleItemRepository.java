package kr.co.aim.domain.repository;

import kr.co.aim.domain.model.NamingRuleItem;

import java.util.List;

public interface NamingRuleItemRepository {

    List<NamingRuleItem> findByRuleIdOrderBySeqAsc(Long ruleId);

    NamingRuleItem save(NamingRuleItem namingRuleItem);
}
