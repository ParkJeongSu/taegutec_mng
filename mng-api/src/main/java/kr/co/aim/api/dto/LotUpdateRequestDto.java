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
    private String orderId;
    private String orderLineNumber;
    private String productionOrderId;
    private Integer seq;
    private String productionStatus;
    private String processStatus;
    private BigDecimal quantity;
    private BigDecimal galQuantity;
    private String mngKey;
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
