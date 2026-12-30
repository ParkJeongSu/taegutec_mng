package kr.co.aim.domain.model;
import kr.co.aim.common.Utils.TsidUtils;
import kr.co.aim.common.handler.HasTransactionInfo;
import kr.co.aim.common.record.TransactionInfo;
import kr.co.aim.domain.command.*;
import lombok.*;

import java.time.LocalDateTime;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
public class Equipment implements HasTransactionInfo {
    private Long id;
    private String equipmentName;
    private Long parentEquipmentId;
    private String equipmentLevel;
    private String equipmentState;
    private String communicationState;
    private Integer loadingCount;
    private Integer processCount;
    private String recipeName;
    private String holdState;
    private String reasonCode;
    private String resourceState;
    private String operationMode;
    private String messageServiceAddress;
    private String eventName;
    private LocalDateTime eventTime;
    private String eventUser;
    private String eventComment;
    private Long productionOrderId;


    public void orderAssign(EquipmentOrderAssignCommand command) {
        setLoadingCount(0);
        setProcessCount(0);
        setProductionOrderId(command.getProductionOrderId());
        if (command.getTransactionInfo() != null) {
            this.apply(command.getTransactionInfo());
        }
    }

    public void processCompleted(EquipmentProcessCompletedCommand command) {
        setLoadingCount(0);
        setProcessCount(0);
        setProductionOrderId(null);
        if (command.getTransactionInfo() != null) {
            this.apply(command.getTransactionInfo());
        }
    }

    public void communicationStateChange(CommunicationStateChangeCommand communicationStateChangeCommand){
        setCommunicationState(communicationStateChangeCommand.getCommunicationState().name());
        this.apply(communicationStateChangeCommand.getTransactionInfo());
    }

    public void equipmentStateReport(EquipmentStateReportCommand command){
        this.apply(command.getTransactionInfo());
        setEquipmentState(command.getEquipmentState().name());
        setCommunicationState(command.getCommunicationState());

    }

    public void equipmentStateChange(EquipmentStateChangeCommand command){
        this.apply(command.getTransactionInfo());
        setEquipmentState(command.getEquipmentState().name());
    }

    public void operationModeChange(EquipmentOperationModeChangeCommand command){
        setOperationMode(command.getEquipmentOperationMode().name());
        this.apply(command.getTransactionInfo());
    }

    public static Equipment create(EquipmentCreateCommand command) {
        Equipment equipment = Equipment.builder()
                .id(TsidUtils.nextId())
                .equipmentName(command.getEquipmentName())
                .parentEquipmentId(command.getParentEquipmentId())
                .equipmentLevel(command.getEquipmentLevel())
                .equipmentState(command.getEquipmentState())
                .communicationState(command.getCommunicationState())
                .loadingCount(command.getLoadingCount())
                .processCount(command.getProcessCount())
                .recipeName(command.getRecipeName())
                .holdState(command.getHoldState())
                .reasonCode(command.getReasonCode())
                .resourceState(command.getResourceState())
                .operationMode(command.getOperationMode())
                .messageServiceAddress(command.getMessageServiceAddress())
                .productionOrderId(command.getProductionOrderId())
                .build();
        if (command.getTransactionInfo() != null) {
            equipment.apply(command.getTransactionInfo());
        }
        return equipment;
    }

    public Equipment update(EquipmentUpdateCommand command) {
        if (command.getParentEquipmentId() != null) setParentEquipmentId(command.getParentEquipmentId());
        if (command.getEquipmentLevel() != null) setEquipmentLevel(command.getEquipmentLevel());
        if (command.getEquipmentState() != null) setEquipmentState(command.getEquipmentState());
        if (command.getCommunicationState() != null) setCommunicationState(command.getCommunicationState());
        if (command.getLoadingCount() != null) setLoadingCount(command.getLoadingCount());
        if (command.getProcessCount() != null) setProcessCount(command.getProcessCount());
        if (command.getRecipeName() != null) setRecipeName(command.getRecipeName());
        if (command.getHoldState() != null) setHoldState(command.getHoldState());
        if (command.getReasonCode() != null) setReasonCode(command.getReasonCode());
        if (command.getResourceState() != null) setResourceState(command.getResourceState());
        if (command.getOperationMode() != null) setOperationMode(command.getOperationMode());
        if (command.getMessageServiceAddress() != null) setMessageServiceAddress(command.getMessageServiceAddress());
        if (command.getProductionOrderId() != null) setProductionOrderId(command.getProductionOrderId());
        if (command.getTransactionInfo() != null) {
            this.apply(command.getTransactionInfo());
        }
        return this;
    }

    public Equipment delete(TransactionInfo tx) {
        if (tx != null) {
            this.apply(tx);
        }
        return this;
    }

}
