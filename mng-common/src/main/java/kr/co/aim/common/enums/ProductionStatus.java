package kr.co.aim.common.enums;

import kr.co.aim.common.handler.MetaDataEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ProductionStatus implements MetaDataEnum {
    WAIT("WAIT"),
    ALLOCATED("ALLOCATED"),
    JOBEND("JOBEND"),
    CONSUMED("CONSUMED"),
    COMPLETED("COMPLETED"),
    PACKED("PACKED"),
    SHIPED("SHIPED");
    private final String value;
}
