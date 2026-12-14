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
@Schema(description = "컨테이너 기준 생산 오더 시작(Start By Container) 요청 DTO")
public class ProductionOrderContainerStartRequestDto {

    @Schema(description = "대상 ProductionOrder ID (TSID 문자열)", example = "877810665130787535", requiredMode = Schema.RequiredMode.REQUIRED)
    private String productionOrderId;

    @Schema(description = "투입 시작할 컨테이너(캐리어)명", example = "CAR-001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String carrierName;

    @Schema(description = "이벤트 이름", example = "ProductionOrderStartedByContainer")
    private String eventName;

    @Schema(description = "이벤트 작업자", example = "SYSTEM")
    private String eventUser;

    @Schema(description = "이벤트 코멘트", example = "Started by container")
    private String eventComment;
}
