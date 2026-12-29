package kr.co.aim.common.format;

import lombok.*;

@Data
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecipeChangedRequestForEASBody {
    private String equipmentName;
    private String productionOrderId;
    private String orderId;
    private String orderLineNumber;
    private RecipeBody recipe;

}
