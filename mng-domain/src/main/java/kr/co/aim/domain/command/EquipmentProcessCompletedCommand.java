package kr.co.aim.domain.command;

import kr.co.aim.common.record.TransactionInfo;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@Builder
public class EquipmentProcessCompletedCommand {
    private final TransactionInfo transactionInfo;
    private final String equipmentName;
    private final Integer loadingCount;
    private final Integer processCount;
    private final Long productionOrderId;
}
