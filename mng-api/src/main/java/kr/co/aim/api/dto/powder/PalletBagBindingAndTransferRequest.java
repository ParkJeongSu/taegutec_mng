package kr.co.aim.api.dto.powder;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@AllArgsConstructor
public class PalletBagBindingAndTransferRequest {
    private Long id; // order의id pk
    private String orderId;
    private String bagId;
    private String lotName;
    private String itemName;
    private String carrierName;
    private BigDecimal quantity;
    private String eventUser;
    private String eventComment;

}
