package kr.co.aim.common.enums;

import kr.co.aim.common.handler.MetaDataEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum EquipmentGroupName implements MetaDataEnum {
    INCOME("INCOME"),
    DOPING("DOPING"),
    REDUCTION("REDUCTION"),
    H2_PURIFICATION("H2_PURIFICATION"),
    SCREEN("SCREEN"),
    BLENDING("BLENDING"),
    MIXING("MIXING"),
    CARBURIZATION("CARBURIZATION"),
    DEAGGLOMERATION("DEAGGLOMERATION"),
    PACKING("PACKING"),
    OTHERS("OTHERS");
    private final String value;
}
