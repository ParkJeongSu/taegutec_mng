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
@Schema(description = "LOT 그룹(LOT_GROUP) 등록 요청 DTO")
public class LotGroupCreateRequestDto {

    @Schema(description = "LOT 그룹명", requiredMode = Schema.RequiredMode.REQUIRED)
    private String lotGroupName;
    private String originalLotGroupName;
    private String lotGroupStatus;
    private String itemId;
    private BigDecimal totalQuantity;
    private String holdState;
    private String reasonCode;
    private String eventName;
    private String eventUser;
    private String eventComment;
}
