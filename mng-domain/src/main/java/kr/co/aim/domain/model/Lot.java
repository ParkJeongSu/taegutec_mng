package kr.co.aim.domain.model;

import kr.co.aim.common.enums.*;
import kr.co.aim.common.record.TransactionInfo;
import kr.co.aim.common.Utils.TsidUtils;
import kr.co.aim.common.handler.HasTransactionInfo;
import kr.co.aim.domain.command.*;
import lombok.*;
import org.apache.commons.lang3.ObjectUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
public class Lot implements HasTransactionInfo {

    private Long id;
    private String lotName;
    private String carrierName;
    private String oldCarrierName;
    private String productDefName;
    private Long lotGroupId;
    private String lotGroupName;
    private String orderId;
    private String orderLineNumber;
    private Long productionOrderId;
    private Integer seq;
    private String lotStatus;
    private String productionStatus;
    private String processStatus;
    private BigDecimal quantity;
    private BigDecimal galQuantity;
    private Long mngKey;
    private LocalDateTime createTime;
    private LocalDateTime dueDate;
    private LocalDateTime validationTime;
    private LocalDateTime jobStartTime;
    private LocalDateTime jobEndTime;
    private String mantiRequestState;
    private LocalDateTime mantiRequestTime;
    private LocalDateTime mantiReplyTime;
    private String rrnRequestState;
    private LocalDateTime rrnRequestTime;
    private LocalDateTime rrnReplyTime;
    private String nextEquipmentName;
    private String holdState;
    private String reasonCode;
    private String eventName;
    private LocalDateTime eventTime;
    private String eventUser;
    private String eventComment;

    public static Lot create(LotCreateCommand command) {
        return Lot.builder()
                .id(TsidUtils.nextId())
                .lotName(command.getLotName())
                .carrierName(command.getCarrierName())
                .oldCarrierName(command.getOldCarrierName())
                .productDefName(command.getProductDefName())
                .lotGroupId(command.getLotGroupId())
                .lotGroupName(command.getLotGroupName())
                .orderId(command.getOrderId())
                .orderLineNumber(command.getOrderLineNumber())
                .productionOrderId(command.getProductionOrderId())
                .lotStatus(command.getLotStatus())
                .productionStatus(command.getProductionStatus())
                .processStatus(command.getProcessStatus())
                .quantity(command.getQuantity())
                .galQuantity(command.getGalQuantity())
                .mngKey(command.getMngKey())
                .createTime(command.getCreateTime())
                .dueDate(command.getDueDate())
                .jobStartTime(command.getJobStartTime())
                .jobEndTime(command.getJobEndTime())
                .mantiRequestState(command.getMantiRequestState())
                .mantiRequestTime(command.getMantiRequestTime())
                .mantiReplyTime(command.getMantiReplyTime())
                .rrnRequestState(command.getRrnRequestState())
                .rrnRequestTime(command.getRrnRequestTime())
                .rrnReplyTime(command.getRrnReplyTime())
                .holdState(command.getHoldState())
                .reasonCode(command.getReasonCode())
                .eventName(command.getTransactionInfo().eventName())
                .eventTime(command.getTransactionInfo().eventTime())
                .eventUser(command.getTransactionInfo().eventUser())
                .eventComment(command.getTransactionInfo().eventComment())
                .build();
    }

    public void ship(LotShipCommand command){
        this.apply(command.getTransactionInfo());
        setProductionStatus(ProductionStatus.SHIPPED.getValue());
    }
    public void unShip(LotUnShipCommand command){
        this.apply(command.getTransactionInfo());
        setProductionStatus(ProductionStatus.PACKED.getValue());
    }

    public void hold(LotHoldCommand command){
        this.apply(command.getTransactionInfo());
        setHoldState(HoldState.ON_HOLD.getValue());
    }
    public void releaseHold(LotHoldReleaseCommand command){
        this.apply(command.getTransactionInfo());
        setHoldState(HoldState.NOT_ON_HOLD.getValue());
    }

    public void allocated(AllocatedCommand command){
        this.apply(command.getTransactionInfo());
        setOrderId(command.getOrderId());
        setOrderLineNumber(command.getOrderLineNumber());
        setProductionOrderId(command.getProductionOrderId());
        setSeq(command.getSeq());
        setProductionStatus(command.getProductionStatus());
    }

    public void allocatedCancel(AllocatedCommand command){
        this.apply(command.getTransactionInfo());
        setOrderId("");
        setOrderLineNumber(command.getOrderLineNumber());
        setProductionOrderId(null);
        setSeq(null);
        setProductionStatus(command.getProductionStatus());
    }


    public void assign(AssignCommand command){
        this.apply(command.getTransactionInfo());
        setCarrierName(command.getCarrierName());
        setQuantity(command.getQuantity());
    }

    public void deAssign(DeassignCommand command){
        this.apply(command.getTransactionInfo());
        setCarrierName("");
    }

    public void loadCompleted(LoadCompletedCommand command){
        this.apply(command.getTransactionInfo());
        setMngKey(TsidUtils.nextId());
        setMantiRequestState(MantiRequestState.WAIT.getValue());
        // port에 도착한 시간 기록
        setMantiRequestTime(command.getTransactionInfo().eventTime());
        setMantiReplyTime(null);
    }

    public void nextRRNReply(NextRRNReplyCommand command){
        this.apply(command.getTransactionInfo());
        setOrderId(command.getOrderId());
        setOrderLineNumber(command.getOrderLineNumber());
        setProductionOrderId(command.getProductionOrderId());
        setSeq(command.getSeq());
        setProductionStatus(ProductionStatus.WAIT.getValue());
        setProcessStatus(ProcessStatus.WAIT.getValue());
        setRrnRequestState(RRNRequestState.COMPLETED.getValue());
        setRrnReplyTime(command.getTransactionInfo().eventTime());
        setNextEquipmentName(command.getNextEquipmentName());
    }

    public void recipeRely(RecipeReplyCommand command){
        this.apply(command.getTransactionInfo());
        setMantiRequestState(MantiRequestState.COMPLETED.getValue());
        setMantiReplyTime(command.getTransactionInfo().eventTime());
    }

    public void recipeTimeOut(RecipeReplyCommand command){
        this.apply(command.getTransactionInfo());
        setMantiRequestState(MantiRequestState.TIMEOUT.getValue());
    }

    public Optional<Lot> deAssignedAndSplit(CarrierDeassignCommand command){
        this.apply(command.getTransactionInfo());
        if(Objects.equals(quantity, BigDecimal.ZERO)){
            setCarrierName(null);
            return Optional.empty();
        }
        else{
            setQuantity( getQuantity().subtract(command.getQuantity()));
            Lot newLot = Lot.builder()
                    .id(TsidUtils.nextId())
                    .lotName(getLotName()) // TODO: NamingRule 을 이용한 신규 lot 발권 로직으로 수정
                    .carrierName(command.getCarrierName())
                    .oldCarrierName(getOldCarrierName())
                    .productDefName(getProductDefName())
                    .lotGroupId(getLotGroupId())
                    .lotGroupName(getLotGroupName())
                    .createTime(getCreateTime())
                    .dueDate(getDueDate())
                    .orderId(getOrderId())
                    .orderLineNumber(getOrderLineNumber())
                    .lotStatus(getLotStatus())
                    .productionStatus(ProductionStatus.WAIT.getValue())
                    .processStatus(ProcessStatus.WAIT.getValue())
                    .quantity(command.getQuantity())
                    .holdState(getHoldState())
                    .reasonCode(getReasonCode())
                    .eventName(command.getTransactionInfo().eventName())
                    .eventTime(command.getTransactionInfo().eventTime())
                    .eventUser(command.getTransactionInfo().eventUser())
                    .eventComment(command.getTransactionInfo().eventComment())
                    .build();

            return Optional.of(newLot);
        }

    }

    public void processJobStarted(ProcessJobStartedCommand command){
        this.apply(command.getTransactionInfo());
        setJobStartTime(command.getTransactionInfo().eventTime());
        setProcessStatus(ProcessStatus.RUN.getValue());
        setProductionStatus(ObjectUtils.isEmpty(command.getProductionStatus()) ? getProductionStatus() : command.getProductionStatus());
    }

    public void processJobEnded(ProcessJobEndedCommand command){
        this.apply(command.getTransactionInfo());
        setQuantity(command.getQuantity());
        setJobEndTime(command.getTransactionInfo().eventTime());
        setProcessStatus(ProcessStatus.COMPLETED.getValue());
        setRrnRequestState(RRNRequestState.REQUESTED.getValue());
        setRrnRequestTime(command.getTransactionInfo().eventTime());
        setRrnReplyTime(null);
    }

    public Lot update(LotUpdateCommand command) {
        if (command.getCarrierName() != null) setCarrierName(command.getCarrierName());
        if (command.getOldCarrierName() != null) setOldCarrierName(command.getOldCarrierName());
        if (command.getProductDefName() != null) setProductDefName(command.getProductDefName());
        if (command.getLotGroupId() != null) setLotGroupId(command.getLotGroupId());
        if (command.getLotGroupName() != null) setLotGroupName(command.getLotGroupName());
        if (command.getOrderId() != null) setOrderId(command.getOrderId());
        if (command.getOrderLineNumber() != null) setOrderLineNumber(command.getOrderLineNumber());
        if (command.getProductionOrderId() != null) setProductionOrderId(command.getProductionOrderId());
        if (command.getSeq() != null) setSeq(command.getSeq());
        if (command.getLotStatus() != null) setLotStatus(command.getLotStatus());
        if (command.getProductionStatus() != null) setProductionStatus(command.getProductionStatus());
        if (command.getProcessStatus() != null) setProcessStatus(command.getProcessStatus());
        if (command.getQuantity() != null) setQuantity(command.getQuantity());
        if (command.getGalQuantity() != null) setGalQuantity(command.getGalQuantity());
        if (command.getMngKey() != null) setMngKey(command.getMngKey());
        if (command.getCreateTime() != null) setCreateTime(command.getCreateTime());
        if (command.getDueDate() != null) setDueDate(command.getDueDate());
        if (command.getValidationTime() != null) setValidationTime(command.getValidationTime());
        if (command.getJobStartTime() != null) setJobStartTime(command.getJobStartTime());
        if (command.getJobEndTime() != null) setJobEndTime(command.getJobEndTime());
        if (command.getMantiRequestState() != null) setMantiRequestState(command.getMantiRequestState());
        if (command.getMantiRequestTime() != null) setMantiRequestTime(command.getMantiRequestTime());
        if (command.getMantiReplyTime() != null) setMantiReplyTime(command.getMantiReplyTime());
        if (command.getRrnRequestState() != null) setRrnRequestState(command.getRrnRequestState());
        if (command.getRrnRequestTime() != null) setRrnRequestTime(command.getRrnRequestTime());
        if (command.getRrnReplyTime() != null) setRrnReplyTime(command.getRrnReplyTime());
        if (command.getNextEquipmentName() != null) setNextEquipmentName(command.getNextEquipmentName());
        if (command.getHoldState() != null) setHoldState(command.getHoldState());
        if (command.getReasonCode() != null) setReasonCode(command.getReasonCode());
        if (command.getTransactionInfo() != null) {
            this.apply(command.getTransactionInfo());
        }
        return this;
    }

    public Lot delete(TransactionInfo tx) {
        if (tx != null) {
            this.setEventName(tx.eventName());
            this.setEventTime(tx.eventTime());
            this.setEventUser(tx.eventUser());
            this.setEventComment(tx.eventComment());
        }
        return this;
    }
}