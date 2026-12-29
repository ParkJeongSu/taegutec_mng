package kr.co.aim.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class NamingRuleItem {

    private Long id;
    private Long ruleId;
    private Integer seq;
    private String itemType;
    private String itemValue;
    private Integer itemLength;
    private String prefix;
    private String suffix;
    private String excludeChars;
    private String resetCycle;
}
