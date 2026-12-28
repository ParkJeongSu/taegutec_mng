package kr.co.aim.api.dto.powder;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "패킹 완료(Packing End) 요청 DTO")
public class PackingEndRequestDto {

    @Schema(description = "대상 ProductionOrder ID (TSID 문자열)", example = "877810665130787535", requiredMode = Schema.RequiredMode.REQUIRED)
    private String productionOrderId;

    @Schema(description = "투입 완료할 패킹-Lot 명 목록", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<PackingLot> lotList;

    @Schema(description = "투입 완료할 pallet 명", example = "pallet1", requiredMode = Schema.RequiredMode.REQUIRED)
    private String carrierName;

    @Schema(description = "이벤트 이름", example = "PackingEnded")
    private String eventName;

    @Schema(description = "이벤트 작업자", example = "SYSTEM")
    private String eventUser;

    @Schema(description = "이벤트 코멘트", example = "Ended packing")
    private String eventComment;
}
