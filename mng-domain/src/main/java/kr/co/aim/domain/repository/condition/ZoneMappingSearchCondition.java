package kr.co.aim.domain.repository.condition;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ZoneMappingSearchCondition {
    private String zoneName;
    private String itemName;
    private String orderLineNumber;
    private Integer priority;
    private String eventName;
    private String eventUser;
}
