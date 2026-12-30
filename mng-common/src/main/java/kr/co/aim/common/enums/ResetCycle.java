package kr.co.aim.common.enums;

import kr.co.aim.common.handler.MetaDataEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ResetCycle implements MetaDataEnum {
    DAILY("DAILY"),
    MONTHLY("MONTHLY"),
    NONE("NONE"),
    BY_PREFIX("BY_PREFIX");
    private final String value;
}
