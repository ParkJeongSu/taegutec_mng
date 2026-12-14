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
@Schema(description = "생산 오더 컨테이너 순번 변경(Container SEQ Modify) 요청 DTO")
public class ProductionOrderContainerSeqModifyRequestDto {

    @Schema(description = "대상 ProductionOrder ID (TSID 문자열)", example = "877810665130787535", requiredMode = Schema.RequiredMode.REQUIRED)
    private String productionOrderId;

    @Schema(description = "순번 변경 대상 컨테이너 목록", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<ContainerSeqItem> containers;

    @Schema(description = "이벤트 이름", example = "ContainerSeqModified")
    private String eventName;

    @Schema(description = "이벤트 작업자", example = "SYSTEM")
    private String eventUser;

    @Schema(description = "이벤트 코멘트", example = "Container sequence modified")
    private String eventComment;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "컨테이너 순번 변경 항목")
    public static class ContainerSeqItem {

        @Schema(description = "컨테이너(캐리어)명", example = "CAR-001", requiredMode = Schema.RequiredMode.REQUIRED)
        private String carrierName;

        @Schema(description = "변경할 순번", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        private Integer seq;
    }
}
