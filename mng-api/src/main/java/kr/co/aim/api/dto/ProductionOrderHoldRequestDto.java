package kr.co.aim.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "생산 오더(PRODUCTION_ORDER) Hold 요청 DTO")
public class ProductionOrderHoldRequestDto {

    @Schema(description = "대상 ProductionOrder ID (TSID 문자열)", example = "877810665130787535", requiredMode = Schema.RequiredMode.REQUIRED)
    private String id;

    @Schema(description = "보류 사유 코드", example = "QUALITY_CHECK")
    private String reasonCode;

    @Schema(description = "이벤트 이름", example = "ProductionOrderHeld")
    private String eventName;

    @Schema(description = "이벤트 작업자", example = "SYSTEM")
    private String eventUser;

    @Schema(description = "이벤트 코멘트", example = "ProductionOrder held")
    private String eventComment;
}
