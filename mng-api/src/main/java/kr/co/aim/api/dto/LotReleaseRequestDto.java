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
@Schema(description = "LOT 보류 해제(Lot Release) 요청 DTO")
public class LotReleaseRequestDto {

    @Schema(description = "대상 Lot ID (TSID 문자열)", example = "877810665130787535", requiredMode = Schema.RequiredMode.REQUIRED)
    private String id;

    @Schema(description = "해제 사유 코드 (선택)", example = "RELEASE_OK")
    private String reasonCode;

    @Schema(description = "이벤트 이름", example = "LotReleased")
    private String eventName;

    @Schema(description = "이벤트 작업자", example = "SYSTEM")
    private String eventUser;

    @Schema(description = "이벤트 코멘트", example = "Lot released")
    private String eventComment;
}
