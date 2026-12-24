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
@Schema(description = "LOT 일괄 출하(Lot Ship) 요청 DTO")
public class LotShipRequestDto {

    @Schema(description = "출하할 Lot 명 목록", example = "[\"LOT-001\", \"LOT-002\"]", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> lotNames;

    @Schema(description = "출하할 Pallet 명", example = "PALLET-001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String carrierName;

    @Schema(description = "이벤트 이름", example = "LotShipped")
    private String eventName;

    @Schema(description = "이벤트 작업자", example = "SYSTEM")
    private String eventUser;

    @Schema(description = "이벤트 코멘트", example = "Lot shipped")
    private String eventComment;
}
