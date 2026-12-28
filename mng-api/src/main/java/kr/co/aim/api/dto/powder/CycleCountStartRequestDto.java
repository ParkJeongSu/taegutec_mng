package kr.co.aim.api.dto.powder;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "재고실사 시작(Cycle Count Start) 요청 DTO")
public class CycleCountStartRequestDto {

    @Schema(description = "대상 ProductionOrder ID (TSID 문자열)", example = "877810665130787535", requiredMode = Schema.RequiredMode.REQUIRED)
    private String productionOrderId;

    @Schema(description = "투입 시작할 Lot 명", example = "LOT-001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String lotName;

    @Schema(description = "투입 시작할 container 명", example = "container1", requiredMode = Schema.RequiredMode.REQUIRED)
    private String carrierName;

    @Schema(description = "carrier 수량", example = "123.123", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal qty;

    @Schema(description = "이벤트 이름", example = "CycleCountStarted")
    private String eventName;

    @Schema(description = "이벤트 작업자", example = "SYSTEM")
    private String eventUser;

    @Schema(description = "이벤트 코멘트", example = "Started cycle count")
    private String eventComment;
}
