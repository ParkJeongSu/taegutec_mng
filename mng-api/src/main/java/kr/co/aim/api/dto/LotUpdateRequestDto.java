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
@Schema(description = "LOT 수정 요청 DTO")
public class LotUpdateRequestDto {

    private String id;
    private String carrierName;

    @Schema(description = "이전 캐리어명", example = "CAR-000")
    private String oldCarrierName;

    @Schema(description = "제품 정의명", example = "PART-001")
    private String productDefName;

    @Schema(description = "LOT 그룹 ID (TSID 문자열)", example = "877810665130787300")
    private String lotGroupId;

    @Schema(description = "LOT 그룹명", example = "LOT_GRP_01")
    private String lotGroupName;
    private String orderId;
    private String orderLineNumber;
    private String productionOrderId;
    private Integer seq;

    @Schema(description = "LOT 상태", example = "ACTIVE")
    private String lotStatus;
    private String productionStatus;
    private String processStatus;
    private BigDecimal quantity;
    private BigDecimal galQuantity;
    private String mngKey;

    @Schema(description = "생성 일시", example = "2026-12-21T09:00:00")
    private LocalDateTime createTime;

    @Schema(description = "납기 일시", example = "2026-12-25T18:00:00")
    private LocalDateTime dueDate;

    private LocalDateTime validationTime;
    private LocalDateTime jobStartTime;
    private LocalDateTime jobEndTime;
    private String mantiRequestState;
    private LocalDateTime mantiRequestTime;
    private LocalDateTime mantiReplyTime;
    private String rrnRequestState;
    private LocalDateTime rrnRequestTime;
    private LocalDateTime rrnReplyTime;
    private String nextEquipmentName;
    private String holdState;
    private String reasonCode;
    private String eventName;
    private String eventUser;
    private String eventComment;
}
