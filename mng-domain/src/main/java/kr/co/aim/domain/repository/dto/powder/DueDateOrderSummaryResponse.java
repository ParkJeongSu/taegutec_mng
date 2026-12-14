package kr.co.aim.domain.repository.dto.powder;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "납기일(dueDate) 기준 입고/오더 진행 현황 및 완료율 통계 응답 DTO")
public class DueDateOrderSummaryResponse {

    @Schema(description = "기준 납기일자", example = "2026-12-14")
    private LocalDate baseDueDate;

    @Schema(description = "조회 대상 오더 유형 (미입력 시 ALL)", example = "MATERIAL_INBOUND")
    private String productionOrderType;

    @Schema(description = "기준 납기일까지 예정인 ProductionOrder 건수", example = "20")
    private Long scheduledCount;

    @Schema(description = "기준 납기일을 초과(경과)한 미완료 ProductionOrder 건수", example = "3")
    private Long overdueCount;

    @Schema(description = "기준 납기일까지 예정인 오더 중 미완료(미입고) 건수", example = "5")
    private Long uncompletedCount;

    @Schema(description = "입고(오더) 완료율 (%)", example = "75.00")
    private BigDecimal completionRate;
}
