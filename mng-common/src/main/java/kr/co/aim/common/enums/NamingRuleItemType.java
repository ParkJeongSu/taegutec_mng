package kr.co.aim.common.enums;

import kr.co.aim.common.handler.MetaDataEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum NamingRuleItemType implements MetaDataEnum {
    CONSTANT("CONSTANT"),
    PARAM("PARAM"),
    DATE("DATE"),
    SERIAL("SERIAL");
    private final String value;
}