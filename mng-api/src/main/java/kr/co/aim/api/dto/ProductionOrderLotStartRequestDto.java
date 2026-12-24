package kr.co.aim.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Lot 기준 생산 오더 시작(Start By Lot) 요청 DTO")
public class ProductionOrderLotStartRequestDto {

    @Schema(description = "대상 ProductionOrder ID (TSID 문자열)", example = "877810665130787535", requiredMode = Schema.RequiredMode.REQUIRED)
    private String productionOrderId;

    @Schema(description = "투입 시작할 Lot 명 목록", example = "[\"LOT-001\", \"LOT-002\"]", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> lotNames;

    @Schema(description = "이벤트 이름", example = "ProductionOrderStartedByLot")
    private String eventName;

    @Schema(description = "이벤트 작업자", example = "SYSTEM")
    private String eventUser;

    @Schema(description = "이벤트 코멘트", example = "Started by lot")
    private String eventComment;
}
