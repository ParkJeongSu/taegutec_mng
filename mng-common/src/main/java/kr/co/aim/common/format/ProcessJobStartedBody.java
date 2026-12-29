package kr.co.aim.common.format;

import lombok.*;

import java.math.BigDecimal;

@Data
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessJobStartedBody {
    private String equipmentName;
    private String portName;
    private String lotName;
    private String lotGroupName;
    private String itemName;
    private String carrierName;
    private String productionOrderId;
    private String recipeName;
    private String orderId;
    private String orderLineNumber;
    private BigDecimal quantity;



}
