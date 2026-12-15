package kr.co.aim.domain.command;

import kr.co.aim.common.record.TransactionInfo;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@RequiredArgsConstructor
@Builder
public class AssignCommand {
    private final TransactionInfo transactionInfo;
    private final String lotName;
    private final String carrierName;
    private final BigDecimal quantity;
}
