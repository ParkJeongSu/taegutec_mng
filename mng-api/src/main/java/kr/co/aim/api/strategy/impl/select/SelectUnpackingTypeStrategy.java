package kr.co.aim.api.strategy.impl.select;

import kr.co.aim.api.strategy.SelectStrategy;
import kr.co.aim.common.enums.CarrierType;
import kr.co.aim.common.enums.ProductionOrderType;
import kr.co.aim.common.enums.ProductionStatus;
import kr.co.aim.domain.model.Lot;
import kr.co.aim.domain.model.ProductionOrder;
import kr.co.aim.domain.repository.LotRepository;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class SelectUnpackingTypeStrategy implements SelectStrategy {

    private final LotRepository lotRepository;

    @Override
    public boolean supports(ProductionOrder productionOrder) {
        return StringUtils.equals(ProductionOrderType.UNPACKING.getValue(), productionOrder.getProductionOrderType());
    }

    @Override
    public List<Lot> selectAvailableCarrier(ProductionOrder productionOrder) {
        return lotRepository.findLotForUnpacking(
                productionOrder.getLotGroupName(),
                ProductionStatus.INBOUND_COMPLETED.getValue(),
                CarrierType.PALLET.getValue()
        );
    }
}