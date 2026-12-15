package kr.co.aim.api.service;

import kr.co.aim.api.dto.LotAssignCarrierRequestDto;
import kr.co.aim.api.dto.LotCreateRequestDto;
import kr.co.aim.api.dto.LotDeassignCarrierRequestDto;
import kr.co.aim.api.dto.LotHoldRequestDto;
import kr.co.aim.api.dto.LotReleaseRequestDto;
import kr.co.aim.api.dto.LotUpdateRequestDto;
import kr.co.aim.common.record.TransactionInfo;
import kr.co.aim.domain.command.LotCreateCommand;
import kr.co.aim.domain.command.LotUpdateCommand;
import kr.co.aim.domain.repository.condition.LotSearchCondition;
import kr.co.aim.domain.repository.dto.powder.LotResponse;
import kr.co.aim.domain.model.Lot;
import kr.co.aim.domain.repository.LotRepository;
import kr.co.aim.domain.repository.dto.LotDeleteRequestDto;
import kr.co.aim.infra.persistence.entity.LotHistoryEntity;
import kr.co.aim.infra.persistence.mapper.LotMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class LotService {

    private final LotRepository lotRepository;
    private final LotMapper lotMapper;
    private final HistoryService historyService;

    @Transactional(value = "mssqlTransactionManager")
    public Lot save(Lot mapping) {
        return lotRepository.save(mapping);
    }

    @Transactional(value = "mssqlTransactionManager")
    public Lot findById(Long id) {
        Optional<Lot> optional = lotRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("해당 Lot Carrier Mapping 정보가 존재하지 않습니다. ID: " + id);
        }
        return optional.get();
    }

    @Transactional(value = "mssqlTransactionManager", readOnly = true)
    public Page<LotResponse> findLotWithConditions(LotSearchCondition condition, Pageable pageable) {
        return lotRepository.findLotWithConditions(condition, pageable);
    }

    @Transactional(value = "mssqlTransactionManager")
    public void deleteLots(List<Long> ids, LotDeleteRequestDto dto) {
        if (ids == null || ids.isEmpty()) return;

        List<Lot> targets = lotRepository.findAllById(ids);
        if (targets.isEmpty()) return;

        String eventName = (dto != null && dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "LotDeleted";
        String eventUser = (dto != null && dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto != null && dto.getEventComment() != null && !dto.getEventComment().trim().isEmpty())
                ? dto.getEventComment().trim() : "Batch Lots deleted";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        for (Lot target : targets) {
            target.delete(tx);
            LotHistoryEntity historyEntity = lotMapper.toHistoryEntity(target);
            historyService.saveHistory(historyEntity);
        }

        lotRepository.deleteAllByIdInBatch(ids);
    }

    @Transactional(value = "mssqlTransactionManager", readOnly = true)
    public List<Lot> findMantiTimeoutTargets(String state, LocalDateTime thresholdTime) {
        return lotRepository.findByMantiRequestStateAndMantiRequestTimeBeforeAndMantiReplyTimeIsNull(state, thresholdTime);
    }

    @Transactional(value = "mssqlTransactionManager")
    public Lot createLot(LotCreateRequestDto dto) {
        if (dto == null || dto.getLotName() == null || dto.getLotName().trim().isEmpty()) {
            throw new IllegalArgumentException("LOT 이름은 필수 입력 항목입니다.");
        }

        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "LotCreated";
        String eventUser = (dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto.getEventComment() != null)
                ? dto.getEventComment().trim() : "Lot created";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        LotCreateCommand command = LotCreateCommand.builder()
                .transactionInfo(tx)
                .lotName(dto.getLotName().trim())
                .carrierName(dto.getCarrierName())
                .orderId(dto.getOrderId())
                .orderLineNumber(dto.getOrderLineNumber())
                .productionOrderId(parseOptionalLong(dto.getProductionOrderId()))
                .productionStatus(dto.getProductionStatus())
                .processStatus(dto.getProcessStatus())
                .quantity(dto.getQuantity())
                .galQuantity(dto.getGalQuantity())
                .mngKey(parseOptionalLong(dto.getMngKey()))
                .jobStartTime(dto.getJobStartTime())
                .jobEndTime(dto.getJobEndTime())
                .mantiRequestState(dto.getMantiRequestState())
                .mantiRequestTime(dto.getMantiRequestTime())
                .mantiReplyTime(dto.getMantiReplyTime())
                .rrnRequestState(dto.getRrnRequestState())
                .rrnRequestTime(dto.getRrnRequestTime())
                .rrnReplyTime(dto.getRrnReplyTime())
                .holdState(dto.getHoldState())
                .reasonCode(dto.getReasonCode())
                .build();

        Lot saved = lotRepository.save(Lot.create(command));
        LotHistoryEntity historyEntity = lotMapper.toHistoryEntity(saved);
        historyService.saveHistory(historyEntity);
        return saved;
    }

    @Transactional(value = "mssqlTransactionManager")
    public Lot updateLot(Long id, LotUpdateRequestDto dto) {
        if (id == null || dto == null) {
            throw new IllegalArgumentException("수정할 LOT ID 또는 정보가 유효하지 않습니다.");
        }
        Optional<Lot> optional = lotRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("수정할 대상 Lot이 존재하지 않습니다. ID: " + id);
        }

        Lot lot = optional.get();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "LotModified";
        String eventUser = (dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto.getEventComment() != null)
                ? dto.getEventComment().trim() : "Lot modified";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        LotUpdateCommand command = LotUpdateCommand.builder()
                .transactionInfo(tx)
                .carrierName(dto.getCarrierName())
                .orderId(dto.getOrderId())
                .orderLineNumber(dto.getOrderLineNumber())
                .productionOrderId(parseOptionalLong(dto.getProductionOrderId()))
                .seq(dto.getSeq())
                .productionStatus(dto.getProductionStatus())
                .processStatus(dto.getProcessStatus())
                .quantity(dto.getQuantity())
                .galQuantity(dto.getGalQuantity())
                .mngKey(parseOptionalLong(dto.getMngKey()))
                .validationTime(dto.getValidationTime())
                .jobStartTime(dto.getJobStartTime())
                .jobEndTime(dto.getJobEndTime())
                .mantiRequestState(dto.getMantiRequestState())
                .mantiRequestTime(dto.getMantiRequestTime())
                .mantiReplyTime(dto.getMantiReplyTime())
                .rrnRequestState(dto.getRrnRequestState())
                .rrnRequestTime(dto.getRrnRequestTime())
                .rrnReplyTime(dto.getRrnReplyTime())
                .nextEquipmentName(dto.getNextEquipmentName())
                .holdState(dto.getHoldState())
                .reasonCode(dto.getReasonCode())
                .build();

        lot.update(command);
        Lot updated = lotRepository.save(lot);
        LotHistoryEntity historyEntity = lotMapper.toHistoryEntity(updated);
        historyService.saveHistory(historyEntity);
        return updated;
    }

    @Transactional(value = "mssqlTransactionManager")
    public void deleteLot(Long id, String eventUser, String eventComment) {
        if (id == null) {
            return;
        }
        Optional<Lot> optional = lotRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("삭제할 대상 Lot이 존재하지 않습니다. ID: " + id);
        }

        Lot lot = optional.get();
        String user = (eventUser != null && !eventUser.trim().isEmpty()) ? eventUser.trim() : "SYSTEM";
        String comment = (eventComment != null && !eventComment.trim().isEmpty()) ? eventComment.trim() : "Lot deleted";
        TransactionInfo tx = TransactionInfo.now("LotDeleted", user, comment);

        lot.delete(tx);
        LotHistoryEntity historyEntity = lotMapper.toHistoryEntity(lot);
        historyService.saveHistory(historyEntity);

        lotRepository.deleteById(id);
    }

    private Long parseOptionalLong(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return Long.parseLong(value.trim());
    }

    @Transactional(value = "mssqlTransactionManager")
    public void assignCarrier(Long id, LotAssignCarrierRequestDto dto) {
        // TODO: 비즈니스 로직 구현
    }

    @Transactional(value = "mssqlTransactionManager")
    public void deassignCarrier(Long id, LotDeassignCarrierRequestDto dto) {
        // TODO: 비즈니스 로직 구현
    }

    @Transactional(value = "mssqlTransactionManager")
    public void holdLot(Long id, LotHoldRequestDto dto) {
        // TODO: 비즈니스 로직 구현
    }

    @Transactional(value = "mssqlTransactionManager")
    public void releaseLot(Long id, LotReleaseRequestDto dto) {
        // TODO: 비즈니스 로직 구현
    }
}