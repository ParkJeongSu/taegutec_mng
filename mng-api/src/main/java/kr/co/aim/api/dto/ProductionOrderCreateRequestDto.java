package kr.co.aim.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "생산 오더(PRODUCTION_ORDER) 등록 요청 DTO")
public class ProductionOrderCreateRequestDto {

    @Schema(description = "오더 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String orderId;
    private String orderLineNumber;
    private String lotName;

    @Schema(description = "LOT 그룹명", example = "LOT_GRP_01")
    private String lotGroupName;
    private String description;
    private String itemName;
    private String recipeName;
    private String carrierName;
    private String idocId;
    private String h2OrderDpLineId;
    private String galKey;
    private String mngKey;
    private String productionOrderType;
    private String productionOrderState;
    private String reportState;
    private String holdState;
    private String reasonCode;
    private String equipmentName;
    private BigDecimal planQuantity;
    private BigDecimal releasedQuantity;
    private BigDecimal startedQuantity;
    private BigDecimal endedQuantity;
    private BigDecimal scrappedQuantity;
    private String materialLotName;
    private String galOrderId;
    private LocalDateTime createTime;
    private LocalDateTime releaseTime;
    private LocalDateTime completeTime;
    private LocalDateTime validationTime;
    private String createUser;
    private String releaseUser;
    private String completeUser;
    private LocalDateTime dueDate;
    private String eventName;
    private String eventUser;
    private String eventComment;
}
