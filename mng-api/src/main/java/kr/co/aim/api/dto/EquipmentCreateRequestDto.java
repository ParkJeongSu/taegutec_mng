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
@Schema(description = "설비(EQUIPMENT) 등록 요청 DTO")
public class EquipmentCreateRequestDto {

    @Schema(description = "설비명", requiredMode = Schema.RequiredMode.REQUIRED)
    private String equipmentName;
    private String parentEquipmentId;
    private String equipmentLevel;
    private String equipmentState;
    private String communicationState;
    private Integer loadingCount;
    private Integer processCount;
    private String recipeName;
    private String holdState;
    private String reasonCode;
    private String resourceState;
    private String operationMode;
    private String messageServiceAddress;
    private String productionOrderId;
    private String eventName;
    private String eventUser;
    private String eventComment;
}
