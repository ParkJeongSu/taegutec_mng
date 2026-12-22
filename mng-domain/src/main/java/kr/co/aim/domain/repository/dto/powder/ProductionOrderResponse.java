package kr.co.aim.domain.repository.dto.powder;

import io.swagger.v3.oas.annotations.media.Schema;
import kr.co.aim.domain.model.ProductionOrder;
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
@Schema(description = "생산 오더(PRODUCTION_ORDER) + 제품 기준정보(PRODUCT_DEF) 통합 조회 응답 DTO")
public class ProductionOrderResponse {

    // 1. ProductionOrder 기본 필드
    @Schema(description = "고유 ID (TSID)", example = "877810665130787535")
    private Long id;

    @Schema(description = "오더 ID", example = "ORD-2026-0001")
    private String orderId;

    @Schema(description = "오더 라인 번호", example = "1")
    private String orderLineNumber;

    @Schema(description = "LOT명", example = "LOT-001")
    private String lotName;

    @Schema(description = "LOT 그룹명", example = "LOT_GRP_01")
    private String lotGroupName;

    @Schema(description = "설명", example = "Production order description")
    private String description;

    @Schema(description = "품목명", example = "PART-001")
    private String itemName;

    @Schema(description = "레시피명", example = "RECIPE-001")
    private String recipeName;

    @Schema(description = "캐리어명", example = "CAR-001")
    private String carrierName;

    @Schema(description = "IDOC ID", example = "1001")
    private Long idocId;

    @Schema(description = "H2 오더 상세 라인 ID", example = "2001")
    private Long h2OrderDpLineId;

    @Schema(description = "GAL 키", example = "GAL-001")
    private String galKey;

    @Schema(description = "MNG 키", example = "3001")
    private Long mngKey;

    @Schema(description = "생산 오더 유형", example = "MATERIAL_INBOUND")
    private String productionOrderType;

    @Schema(description = "생산 오더 상태", example = "CREATED")
    private String productionOrderState;

    @Schema(description = "보고 상태", example = "WAIT")
    private String reportState;

    @Schema(description = "보류 상태", example = "NOT_ON_HOLD")
    private String holdState;

    @Schema(description = "사유 코드", example = "NONE")
    private String reasonCode;

    @Schema(description = "설비명", example = "EQP-01")
    private String equipmentName;

    @Schema(description = "계획 수량", example = "100.00")
    private BigDecimal planQuantity;

    @Schema(description = "출고(진행) 수량", example = "50.00")
    private BigDecimal releasedQuantity;

    @Schema(description = "시작 수량", example = "50.00")
    private BigDecimal startedQuantity;

    @Schema(description = "완료 수량", example = "40.00")
    private BigDecimal endedQuantity;

    @Schema(description = "스크랩 수량", example = "0.00")
    private BigDecimal scrappedQuantity;

    @Schema(description = "자재 LOT명", example = "MLOT-001")
    private String materialLotName;

    @Schema(description = "GAL 오더 ID", example = "GORD-001")
    private String galOrderId;

    @Schema(description = "생성 일시", example = "2026-12-11T09:00:00")
    private LocalDateTime createTime;

    @Schema(description = "출고 일시", example = "2026-12-11T09:10:00")
    private LocalDateTime releaseTime;

    @Schema(description = "완료 일시", example = "2026-12-11T10:00:00")
    private LocalDateTime completeTime;

    @Schema(description = "검증 일시", example = "2026-12-11T09:05:00")
    private LocalDateTime validationTime;

    @Schema(description = "생성 사용자", example = "MNG")
    private String createUser;

    @Schema(description = "출고 사용자", example = "SYSTEM")
    private String releaseUser;

    @Schema(description = "완료 사용자", example = "SYSTEM")
    private String completeUser;

    @Schema(description = "납기 일시", example = "2026-12-15T18:00:00")
    private LocalDateTime dueDate;

    @Schema(description = "이벤트명", example = "ProductionOrderCreated")
    private String eventName;

    @Schema(description = "이벤트 일시", example = "2026-12-11T09:00:00")
    private LocalDateTime eventTime;

    @Schema(description = "이벤트 작업자", example = "SYSTEM")
    private String eventUser;

    @Schema(description = "이벤트 코멘트", example = "Created")
    private String eventComment;

    // 2. ProductDef 조인 필드
    @Schema(description = "제품 기준정보 ID (TSID 문자열, 미매칭 시 null)", example = "877810665130787999")
    private String productDefId;

    @Schema(description = "제품 기준정보명 (PRODUCT_DEF.PRODUCT_DEF_NAME)", example = "PART-001")
    private String productDefName;

    @Schema(description = "공장명 (PRODUCT_DEF.FACTORY_NAME)", example = "POWDER")
    private String factoryName;

    @Schema(description = "제품 설명 1 (PRODUCT_DEF.DESCRIPTION1)", example = "제품 설명 1")
    private String productDescription1;

    @Schema(description = "제품 설명 2 (PRODUCT_DEF.DESCRIPTION2)", example = "제품 설명 2")
    private String productDescription2;

    @Schema(description = "비율 (PRODUCT_DEF.RATIO)", example = "1.00")
    private BigDecimal ratio;

    @Schema(description = "기본 입고 수량 (PRODUCT_DEF.DEFAULT_RECEIVE_QUANTITY)", example = "100.00")
    private BigDecimal defaultReceiveQuantity;

    @Schema(description = "허용 오차 값 (PRODUCT_DEF.TOLERANCE_VAL)", example = "0.50")
    private BigDecimal toleranceVal;

    @Schema(description = "기본 적재/할당 존 이름 (ZONE_MAPPING 기준 최우선 순위)", example = "ZONE-01")
    private String defaultZoneName;

    public static ProductionOrderResponse fromOrder(ProductionOrder order) {
        if (order == null) {
            return null;
        }
        return ProductionOrderResponse.builder()
                .id(order.getId())
                .orderId(order.getOrderId())
                .orderLineNumber(order.getOrderLineNumber())
                .lotName(order.getLotName())
                .lotGroupName(order.getLotGroupName())
                .description(order.getDescription())
                .itemName(order.getItemName())
                .recipeName(order.getRecipeName())
                .carrierName(order.getCarrierName())
                .idocId(order.getIdocId())
                .h2OrderDpLineId(order.getH2OrderDpLineId())
                .galKey(order.getGalKey())
                .mngKey(order.getMngKey())
                .productionOrderType(order.getProductionOrderType())
                .productionOrderState(order.getProductionOrderState())
                .reportState(order.getReportState())
                .holdState(order.getHoldState())
                .reasonCode(order.getReasonCode())
                .equipmentName(order.getEquipmentName())
                .planQuantity(order.getPlanQuantity())
                .releasedQuantity(order.getReleasedQuantity())
                .startedQuantity(order.getStartedQuantity())
                .endedQuantity(order.getEndedQuantity())
                .scrappedQuantity(order.getScrappedQuantity())
                .materialLotName(order.getMaterialLotName())
                .galOrderId(order.getGalOrderId())
                .createTime(order.getCreateTime())
                .releaseTime(order.getReleaseTime())
                .completeTime(order.getCompleteTime())
                .validationTime(order.getValidationTime())
                .createUser(order.getCreateUser())
                .releaseUser(order.getReleaseUser())
                .completeUser(order.getCompleteUser())
                .dueDate(order.getDueDate())
                .eventName(order.getEventName())
                .eventTime(order.getEventTime())
                .eventUser(order.getEventUser())
                .eventComment(order.getEventComment())
                .build();
    }
}
