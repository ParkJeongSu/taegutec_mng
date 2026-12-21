package kr.co.aim.domain.model;
import kr.co.aim.common.Utils.TsidUtils;
import kr.co.aim.common.enums.PortTransportState;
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
public class Port implements HasTransactionInfo {
    private Long id;
    private String equipmentName;
    private String portName;
    private String portType;
    private String description;
    private String connectedStocker;
    private String transportMode;
    private String portState;
    private String resourceState;
    private String transportState;
    private String carrierName;
    private Long transportJobId;
    private String eventName;
    private LocalDateTime eventTime;
    private String eventUser;
    private String eventComment;

    public void portTypeChanged(PortTypeChangedCommand command){
        this.apply(command.getTransactionInfo());
        setPortType(command.getPortType().getValue());
    }

    public void loadRequest(LoadRequestCommand command){
        this.apply(command.getTransactionInfo());
        setTransportState(PortTransportState.READY_TO_LOAD.getValue());
    }

    public void loadCompleted(LoadCompletedCommand command){
        this.apply(command.getTransactionInfo());
        setCarrierName(command.getCarrierName());
        setTransportState(PortTransportState.READY_TO_PROCESS.getValue());
    }

    public void unloadCompleted(UnLoadCompletedCommand command){
        this.apply(command.getTransactionInfo());
        setCarrierName("");
        setTransportState(PortTransportState.READY_TO_LOAD.getValue());
    }

    public void unloadRequest(UnLoadRequestCommand command){
        this.apply(command.getTransactionInfo());
        setTransportState(PortTransportState.READY_TO_UNLOAD.getValue());
    }

    public void transportModeChanged(PortTransportModeChangedCommand command){
        this.apply(command.getTransactionInfo());
        setTransportMode(command.getPortTransportModeName());
    }
    public void portStateChanged(PortStateChangedCommand command){
        this.apply(command.getTransactionInfo());
        setPortState(command.getPortState().name());
    }

    public void transportStateChanged(PortTransportStateChangedCommand command){
        this.apply(command.getTransactionInfo());
        setTransportState(command.getPortTransportStateName());
    }

    public static Port create(PortCreateCommand command) {
        Port port = Port.builder()
                .id(TsidUtils.nextId())
                .equipmentName(command.getEquipmentName())
                .portName(command.getPortName())
                .portType(command.getPortType())
                .description(command.getDescription())
                .connectedStocker(command.getConnectedStocker())
                .transportMode(command.getTransportMode())
                .portState(command.getPortState())
                .resourceState(command.getResourceState())
                .transportState(command.getTransportState())
                .carrierName(command.getCarrierName())
                .transportJobId(command.getTransportJobId())
                .build();
        if (command.getTransactionInfo() != null) {
            port.apply(command.getTransactionInfo());
        }
        return port;
    }

    public Port update(PortUpdateCommand command) {
        if (command.getPortType() != null) setPortType(command.getPortType());
        if (command.getDescription() != null) setDescription(command.getDescription());
        if (command.getConnectedStocker() != null) setConnectedStocker(command.getConnectedStocker());
        if (command.getTransportMode() != null) setTransportMode(command.getTransportMode());
        if (command.getPortState() != null) setPortState(command.getPortState());
        if (command.getResourceState() != null) setResourceState(command.getResourceState());
        if (command.getTransportState() != null) setTransportState(command.getTransportState());
        if (command.getCarrierName() != null) setCarrierName(command.getCarrierName());
        if (command.getTransportJobId() != null) setTransportJobId(command.getTransportJobId());
        if (command.getTransactionInfo() != null) {
            this.apply(command.getTransactionInfo());
        }
        return this;
    }

    public Port delete(TransactionInfo tx) {
        if (tx != null) {
            this.apply(tx);
        }
        return this;
    }
}
