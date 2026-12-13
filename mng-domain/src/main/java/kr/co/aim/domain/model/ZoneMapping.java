package kr.co.aim.domain.model;

import kr.co.aim.common.record.TransactionInfo;
import kr.co.aim.common.Utils.TsidUtils;
import kr.co.aim.common.handler.HasTransactionInfo;
import kr.co.aim.domain.command.ZoneMappingCreateCommand;
import kr.co.aim.domain.command.ZoneMappingUpdateCommand;
import lombok.*;

import java.time.LocalDateTime;

@Setter
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ZoneMapping implements HasTransactionInfo {
    private Long id;
    private String zoneName;
    private String itemName;
    private String orderLineNumber;
    private Integer priority;
    private String eventName;
    private LocalDateTime eventTime;
    private String eventUser;
    private String eventComment;

    public static ZoneMapping create(ZoneMappingCreateCommand command) {
        ZoneMapping zoneMapping = ZoneMapping.builder()
                .id(TsidUtils.nextId())
                .zoneName(command.getZoneName())
                .itemName(command.getItemName())
                .orderLineNumber(command.getOrderLineNumber())
                .priority(command.getPriority())
                .build();

        if (command.getTransactionInfo() != null) {
            zoneMapping.setEventName(command.getTransactionInfo().eventName());
            zoneMapping.setEventTime(command.getTransactionInfo().eventTime());
            zoneMapping.setEventUser(command.getTransactionInfo().eventUser());
            zoneMapping.setEventComment(command.getTransactionInfo().eventComment());
        }
        return zoneMapping;
    }

    public ZoneMapping update(ZoneMappingUpdateCommand command) {
        if (command.getZoneName() != null) {
            setZoneName(command.getZoneName());
        }
        if (command.getItemName() != null) {
            setItemName(command.getItemName());
        }
        if (command.getOrderLineNumber() != null) {
            setOrderLineNumber(command.getOrderLineNumber());
        }
        if (command.getPriority() != null) {
            setPriority(command.getPriority());
        }
        if (command.getTransactionInfo() != null) {
            setEventName(command.getTransactionInfo().eventName());
            setEventTime(command.getTransactionInfo().eventTime());
            setEventUser(command.getTransactionInfo().eventUser());
            setEventComment(command.getTransactionInfo().eventComment());
        }
        return this;
    }

    public ZoneMapping delete(TransactionInfo tx) {
        if (tx != null) {
            this.setEventName(tx.eventName());
            this.setEventTime(tx.eventTime());
            this.setEventUser(tx.eventUser());
            this.setEventComment(tx.eventComment());
        }
        return this;
    }
}