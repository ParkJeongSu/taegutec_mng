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
@Schema(description = "생산 오더 Lot 직접 할당 해제(Lot Deassign) 요청 DTO")
public class ProductionOrderLotDeassignRequestDto {

    @Schema(description = "대상 ProductionOrder ID (TSID 문자열)", example = "877810665130787535", requiredMode = Schema.RequiredMode.REQUIRED)
    private String productionOrderId;

    @Schema(description = "할당 해제할 Lot 명 목록", example = "[\"LOT-001\", \"LOT-002\"]", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> lotNames;

    @Schema(description = "이벤트 이름", example = "LotDeassigned")
    private String eventName;

    @Schema(description = "이벤트 작업자", example = "SYSTEM")
    private String eventUser;

    @Schema(description = "이벤트 코멘트", example = "Lot deassigned")
    private String eventComment;
}
