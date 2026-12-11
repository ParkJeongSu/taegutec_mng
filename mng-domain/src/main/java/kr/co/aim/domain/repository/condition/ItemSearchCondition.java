package kr.co.aim.domain.repository.condition;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "통합 품목(Item) 검색 조건")
public class ItemSearchCondition {

    @Schema(description = "품목명 (부분 일치)", example = "ITEM")
    private String itemName;

    @Schema(description = "품목 구분 (PRODUCT 또는 MATERIAL, 미입력 시 전체 조회)", example = "PRODUCT")
    private String itemType;
}
