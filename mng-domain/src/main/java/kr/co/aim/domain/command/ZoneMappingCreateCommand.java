package kr.co.aim.domain.command;

import kr.co.aim.common.record.TransactionInfo;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@Builder
public class ZoneMappingCreateCommand {
    private final TransactionInfo transactionInfo;
    private final String zoneName;
    private final String itemName;
    private final String orderLineNumber;
    private final Integer priority;
}
