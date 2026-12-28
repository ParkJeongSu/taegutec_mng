package kr.co.aim.api.dto.powder;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "패킹 Lot 정보 DTO")
public class PackingLot {

    @Schema(description = "패킹 Lot 명", example = "LOT-001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String lotName;

    @Schema(description = "패킹 수량", example = "10.5", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal qty;
}
