package kr.co.aim.common.format;

import lombok.*;

import java.util.List;

@Data
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CarrierInfoDownloadSendBody {
    private String equipmentName;
    private String portName;
    private String carrierName;
    private String productionOrderId;
    private String lotName;
    private String lotGroupName;
    private String itemName;
    private String orderId;
    private String orderLineNumber;
    private String quantity;
    private String totalQuantity;
    private String lastFlag;
    private RecipeBody recipe;
}
