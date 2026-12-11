package kr.co.aim.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import kr.co.aim.domain.model.MaterialDef;
import kr.co.aim.domain.model.ProductDef;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "통합 품목(ProductDef + MaterialDef) 응답 DTO")
public class ItemResponse {

    // 1. 공통 식별 및 이름 필드
    @Schema(description = "고유 ID (TSID 문자열)", example = "877810665130787535")
    private String id;

    @Schema(description = "품목명 (ProductDef: productDefName, MaterialDef: materialDefName)", example = "ITEM-001")
    private String itemName;

    @Schema(description = "품목 구분 (PRODUCT / MATERIAL)", example = "PRODUCT")
    private String itemType;

    // 2. ProductDef 전용 필드
    @Schema(description = "공장명 (ProductDef 전용)", example = "POWDER")
    private String factoryName;

    @Schema(description = "설명 1 (ProductDef 전용)", example = "제품 설명 1")
    private String description1;

    @Schema(description = "설명 2 (ProductDef 전용)", example = "제품 설명 2")
    private String description2;

    @Schema(description = "비율 (ProductDef 전용)", example = "1.00")
    private BigDecimal ratio;

    @Schema(description = "기본 입고 수량 (ProductDef 전용)", example = "100.00")
    private BigDecimal defaultReceiveQuantity;

    @Schema(description = "허용 오차 값 (ProductDef 전용)", example = "0.50")
    private BigDecimal toleranceVal;

    // 3. MaterialDef 전용 필드
    @Schema(description = "설명 (MaterialDef 전용)", example = "원자재 설명")
    private String description;

    @Schema(description = "자재 분류 ID (MaterialDef 전용, TSID 문자열)", example = "877810665130787100")
    private String materialClassId;

    @Schema(description = "자재 그룹 ID (MaterialDef 전용, TSID 문자열)", example = "877810665130787200")
    private String materialGroupId;

    @Schema(description = "단위 (MaterialDef 전용)", example = "KG")
    private String unit;

    @Schema(description = "시리얼 추적 여부 (MaterialDef 전용)", example = "Y")
    private String isSerialTracked;

    // 4. 공통 트랜잭션 이력 필드
    @Schema(description = "이벤트명", example = "ProductDefCreated")
    private String eventName;

    @Schema(description = "이벤트 일시", example = "2026-12-11T09:00:00")
    private LocalDateTime eventTime;

    @Schema(description = "이벤트 작업자", example = "SYSTEM")
    private String eventUser;

    @Schema(description = "이벤트 코멘트", example = "Created")
    private String eventComment;

    public static ItemResponse fromProductDef(ProductDef domain) {
        if (domain == null) {
            return null;
        }
        return ItemResponse.builder()
                .id(domain.getId() != null ? String.valueOf(domain.getId()) : null)
                .itemName(domain.getProductDefName())
                .itemType("PRODUCT")
                .factoryName(domain.getFactoryName())
                .description1(domain.getDescription1())
                .description2(domain.getDescription2())
                .ratio(domain.getRatio())
                .defaultReceiveQuantity(domain.getDefaultReceiveQuantity())
                .toleranceVal(domain.getToleranceVal())
                .eventName(domain.getEventName())
                .eventTime(domain.getEventTime())
                .eventUser(domain.getEventUser())
                .eventComment(domain.getEventComment())
                .build();
    }

    public static ItemResponse fromMaterialDef(MaterialDef domain) {
        if (domain == null) {
            return null;
        }
        return ItemResponse.builder()
                .id(domain.getId() != null ? String.valueOf(domain.getId()) : null)
                .itemName(domain.getMaterialDefName())
                .itemType("MATERIAL")
                .description(domain.getDescription())
                .materialClassId(domain.getMaterialClassId() != null ? String.valueOf(domain.getMaterialClassId()) : null)
                .materialGroupId(domain.getMaterialGroupId() != null ? String.valueOf(domain.getMaterialGroupId()) : null)
                .unit(domain.getUnit())
                .isSerialTracked(domain.getIsSerialTracked())
                .eventName(domain.getEventName())
                .eventTime(domain.getEventTime())
                .eventUser(domain.getEventUser())
                .eventComment(domain.getEventComment())
                .build();
    }
}
