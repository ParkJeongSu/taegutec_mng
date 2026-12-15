package kr.co.aim.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "LOT 캐리어 할당 해제(Lot Deassign Carrier) 요청 DTO")
public class LotDeassignCarrierRequestDto {

    @Schema(description = "대상 Lot ID (TSID 문자열)", example = "877810665130787535", requiredMode = Schema.RequiredMode.REQUIRED)
    private String id;

    @Schema(description = "해제할 캐리어명", example = "CAR-001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String carrierName;

    @Schema(description = "분할/해제 수량 (선택)", example = "100.00")
    private BigDecimal quantity;

    @Schema(description = "이벤트 이름", example = "LotCarrierDeassigned")
    private String eventName;

    @Schema(description = "이벤트 작업자", example = "SYSTEM")
    private String eventUser;

    @Schema(description = "이벤트 코멘트", example = "Carrier deassigned from lot")
    private String eventComment;
}
