package kr.co.aim.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import kr.co.aim.common.Utils.TsidUtils;
import kr.co.aim.common.enums.HoldState;
import kr.co.aim.common.enums.ProcessStatus;
import kr.co.aim.common.enums.RRNRequestState;
import kr.co.aim.common.handler.HasTransactionInfo;
import kr.co.aim.common.record.TransactionInfo;
import kr.co.aim.domain.command.*;
import lombok.*;
import org.apache.commons.lang3.ObjectUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Builder
public class ProductionOrder implements HasTransactionInfo {

    private Long id;
    private String orderId;
    private String orderLineNumber;
    private String lotName;
    private String lotGroupName;
    private String description;
    private String itemName;
    private String recipeName;
    private String carrierName;
    private Long idocId;
    private Long h2OrderDpLineId;
    private String galKey;
    private Long mngKey;
    private String productionOrderType;
    private String productionOrderState;
    private String reportState;
    private String holdState;
    private String reasonCode;
    private String equipmentName;
    private BigDecimal planQuantity;
    private BigDecimal releasedQuantity;
    private BigDecimal startedQuantity;
    private BigDecimal endedQuantity;
    private BigDecimal scrappedQuantity;
    private String materialLotName;
    private String galOrderId;
    private LocalDateTime createTime;
    private LocalDateTime releaseTime;
    private LocalDateTime completeTime;
    private LocalDateTime validationTime;
    private String createUser;
    private String releaseUser;
    private String completeUser;
    private LocalDateTime dueDate;
    private String eventName;
    private LocalDateTime eventTime;
    private String eventUser;
    private String eventComment;

    public static ProductionOrder create(ProductionOrderCreateCommand command) {
        return ProductionOrder
                .builder()
                .id(TsidUtils.nextId())
                .orderId(command.getOrderId())
                .orderLineNumber(command.getOrderLineNumber())
                .lotName(command.getLotName())
                .lotGroupName(command.getLotGroupName())
                .description(command.getDescription())
                .itemName(command.getItemName())
                .recipeName(command.getRecipeName())
                .carrierName(command.getCarrierName())
                .idocId(command.getIdocId())
                .h2OrderDpLineId(command.getH2OrderDpLineId())
                .galKey(command.getGalKey())
                .productionOrderType(command.getProductionOrderType())
                .productionOrderState(command.getProductionOrderState())
                .holdState(command.getHoldState())
                .reasonCode(command.getReasonCode())
                .equipmentName(command.getEquipmentName())
                .planQuantity(command.getPlanQuantity())
                .releasedQuantity(command.getReleasedQuantity())
                .startedQuantity(command.getStartedQuantity())
                .endedQuantity(command.getEndedQuantity())
                .scrappedQuantity(command.getScrappedQuantity())
                .materialLotName(command.getMaterialLotName())
                .galOrderId(command.getGalOrderId())
                .createTime(command.getCreateTime())
                .releaseTime(command.getReleaseTime())
                .completeTime(command.getCompleteTime())
                .validationTime(command.getValidationTime())
                .createUser(command.getCreateUser())
                .releaseUser(command.getReleaseUser())
                .completeUser(command.getCompleteUser())
                .dueDate(command.getDueDate())
                .eventName(command.getTransactionInfo().eventName())
                .eventTime(command.getTransactionInfo().eventTime())
                .eventUser(command.getTransactionInfo().eventUser())
                .eventComment(command.getTransactionInfo().eventComment())
                .build();
    }

    public void change(ProductionOrderChangeCommand command){
        apply(command.getTransactionInfo());
        setProductionOrderState( ObjectUtils.isEmpty(command.getProductionOrderState()) ? getProductionOrderState() : command.getProductionOrderState());
        setH2OrderDpLineId(ObjectUtils.isEmpty(command.getH2OrderDpLineId()) ? getH2OrderDpLineId() : command.getH2OrderDpLineId());
        setGalKey(ObjectUtils.isEmpty(command.getGalKey()) ? getGalKey() :command.getGalKey());
        setMngKey(ObjectUtils.isEmpty(command.getMngKey()) ? getMngKey() :command.getMngKey());
        setItemName(ObjectUtils.isEmpty(command.getItemName()) ? getItemName() :command.getItemName());
        setRecipeName(ObjectUtils.isEmpty(command.getRecipeName()) ? getRecipeName() :command.getRecipeName());
        setCarrierName(ObjectUtils.isEmpty(command.getCarrierName()) ? getCarrierName() :command.getCarrierName());
        setIdocId(ObjectUtils.isEmpty(command.getIdocId()) ? getIdocId() :command.getIdocId());
        setH2OrderDpLineId(ObjectUtils.isEmpty(command.getH2OrderDpLineId()) ? getH2OrderDpLineId() :command.getH2OrderDpLineId());
        setGalKey(ObjectUtils.isEmpty(command.getGalKey()) ? getGalKey() :command.getGalKey());
        setMngKey(ObjectUtils.isEmpty(command.getMngKey()) ? getMngKey() :command.getMngKey());
        setProductionOrderType(ObjectUtils.isEmpty(command.getProductionOrderType()) ? getProductionOrderType() :command.getProductionOrderType());
        setProductionOrderState(ObjectUtils.isEmpty(command.getProductionOrderState()) ? getProductionOrderState() :command.getProductionOrderState());
        setReportState(ObjectUtils.isEmpty(command.getReportState()) ? getReportState() :command.getReportState());
        setHoldState(ObjectUtils.isEmpty(command.getHoldState()) ? getHoldState() :command.getHoldState());
        setReasonCode(ObjectUtils.isEmpty(command.getReasonCode()) ? getReasonCode() :command.getReasonCode());
        setEquipmentName(ObjectUtils.isEmpty(command.getEquipmentName()) ? getEquipmentName() :command.getEquipmentName());
        setPlanQuantity(ObjectUtils.isEmpty(command.getPlanQuantity()) ? getPlanQuantity() :command.getPlanQuantity());
        setReleasedQuantity(ObjectUtils.isEmpty(command.getReleasedQuantity()) ? getReleasedQuantity() :command.getReleasedQuantity());
        setStartedQuantity(ObjectUtils.isEmpty(command.getStartedQuantity()) ? getStartedQuantity() :command.getStartedQuantity());
        setEndedQuantity(ObjectUtils.isEmpty(command.getEndedQuantity()) ? getEndedQuantity() :command.getEndedQuantity());
        setScrappedQuantity(ObjectUtils.isEmpty(command.getScrappedQuantity()) ? getScrappedQuantity() :command.getScrappedQuantity());
        //setCreateTime(ObjectUtils.isEmpty(command.getCreateTime()) ? getCreateTime() :command.getCreateTime());
        setReleaseTime(ObjectUtils.isEmpty(command.getReleaseTime()) ? getReleaseTime() :command.getReleaseTime());
        setCompleteTime(ObjectUtils.isEmpty(command.getCompleteTime()) ? getCompleteTime() :command.getCompleteTime());
        setValidationTime(ObjectUtils.isEmpty(command.getValidationTime()) ? getValidationTime() :command.getValidationTime());
        setCreateUser(ObjectUtils.isEmpty(command.getCreateUser()) ? getCreateUser() :command.getCreateUser());
        setReleaseUser(ObjectUtils.isEmpty(command.getReleaseUser()) ? getReleaseUser() :command.getReleaseUser());
        setCompleteUser(ObjectUtils.isEmpty(command.getCompleteUser()) ? getCompleteUser() :command.getCompleteUser());
        setDueDate(ObjectUtils.isEmpty(command.getDueDate()) ? getDueDate() :command.getDueDate());

    }

    public void updateState(ProductionOrderUpdateStateCommand command){
        apply(command.getTransactionInfo());
        setProductionOrderState(command.getProductionOrderState());
        if (command.getReportState() != null) setReportState(command.getReportState());
    }

    public void processJobStarted(ProcessJobStartedCommand command){
        this.apply(command.getTransactionInfo());
        setCarrierName(command.getCarrierName());
        setReleasedQuantity(getReleasedQuantity().add(command.getQuantity()));
        setStartedQuantity(getStartedQuantity().add(command.getQuantity()));
        if(ObjectUtils.isEmpty(getReleaseTime())){
            setReleaseTime(command.getTransactionInfo().eventTime());
        }
    }

    public void transportJobCompleted(TransportJobCompletedCommand command) {
        if (command.getTransactionInfo() != null) {
            this.apply(command.getTransactionInfo());
            if (command.getTransactionInfo().eventTime() != null) {
                setCompleteTime(command.getTransactionInfo().eventTime());
            }
        }
        if(command.getLotName()!=null) setLotName(command.getLotName());
        if (command.getCarrierName() != null) setCarrierName(command.getCarrierName());
        if (command.getQuantity() != null) {
            if (getEndedQuantity() != null) {
                setEndedQuantity(getEndedQuantity().add(command.getQuantity()));
            }
        }
    }

    public void processJobEnded(ProcessJobEndedCommand command) {
        if (command.getTransactionInfo() != null) {
            this.apply(command.getTransactionInfo());
            if (command.getTransactionInfo().eventTime() != null) {
                setCompleteTime(command.getTransactionInfo().eventTime());
            }
        }
        if (command.getCarrierName() != null) setCarrierName(command.getCarrierName());
        if (command.getQuantity() != null) {
            if (getReleasedQuantity() != null) {
                setReleasedQuantity(getReleasedQuantity().subtract(command.getQuantity()));
            }
            if (getEndedQuantity() != null) {
                setEndedQuantity(getEndedQuantity().add(command.getQuantity()));
            }
        }
    }

    public ProductionOrder update(ProductionOrderUpdateCommand command) {
        if (command.getLotName() != null) setLotName(command.getLotName());
        if (command.getLotGroupName() != null) setLotGroupName(command.getLotGroupName());
        if (command.getDescription() != null) setDescription(command.getDescription());
        if (command.getItemName() != null) setItemName(command.getItemName());
        if (command.getRecipeName() != null) setRecipeName(command.getRecipeName());
        if (command.getCarrierName() != null) setCarrierName(command.getCarrierName());
        if (command.getIdocId() != null) setIdocId(command.getIdocId());
        if (command.getH2OrderDpLineId() != null) setH2OrderDpLineId(command.getH2OrderDpLineId());
        if (command.getGalKey() != null) setGalKey(command.getGalKey());
        if (command.getMngKey() != null) setMngKey(command.getMngKey());
        if (command.getProductionOrderType() != null) setProductionOrderType(command.getProductionOrderType());
        if (command.getProductionOrderState() != null) setProductionOrderState(command.getProductionOrderState());
        if (command.getReportState() != null) setReportState(command.getReportState());
        if (command.getHoldState() != null) setHoldState(command.getHoldState());
        if (command.getReasonCode() != null) setReasonCode(command.getReasonCode());
        if (command.getEquipmentName() != null) setEquipmentName(command.getEquipmentName());
        if (command.getPlanQuantity() != null) setPlanQuantity(command.getPlanQuantity());
        if (command.getReleasedQuantity() != null) setReleasedQuantity(command.getReleasedQuantity());
        if (command.getStartedQuantity() != null) setStartedQuantity(command.getStartedQuantity());
        if (command.getEndedQuantity() != null) setEndedQuantity(command.getEndedQuantity());
        if (command.getScrappedQuantity() != null) setScrappedQuantity(command.getScrappedQuantity());
        if (command.getMaterialLotName() != null) setMaterialLotName(command.getMaterialLotName());
        if (command.getGalOrderId() != null) setGalOrderId(command.getGalOrderId());
        if (command.getReleaseTime() != null) setReleaseTime(command.getReleaseTime());
        if (command.getCompleteTime() != null) setCompleteTime(command.getCompleteTime());
        if (command.getValidationTime() != null) setValidationTime(command.getValidationTime());
        if (command.getReleaseUser() != null) setReleaseUser(command.getReleaseUser());
        if (command.getCompleteUser() != null) setCompleteUser(command.getCompleteUser());
        if (command.getDueDate() != null) setDueDate(command.getDueDate());
        if (command.getTransactionInfo() != null) {
            this.apply(command.getTransactionInfo());
        }
        return this;
    }

    public ProductionOrder delete(TransactionInfo tx) {
        if (tx != null) {
            this.apply(tx);
        }
        return this;
    }

    public void hold(HoldCommand command){
        this.apply(command.getTransactionInfo());
        setHoldState(HoldState.ON_HOLD.getValue());
    }
    public void releaseHold(HoldReleaseCommand command){
        this.apply(command.getTransactionInfo());
        setHoldState(HoldState.NOT_ON_HOLD.getValue());
    }

}
