package kr.co.aim.api.service;

import kr.co.aim.api.dto.EquipmentCreateRequestDto;
import kr.co.aim.api.dto.EquipmentUpdateRequestDto;
import kr.co.aim.common.record.TransactionInfo;
import kr.co.aim.domain.command.EquipmentCreateCommand;
import kr.co.aim.domain.command.EquipmentUpdateCommand;
import kr.co.aim.domain.repository.condition.EquipmentSearchCondition;
import kr.co.aim.domain.repository.dto.EquipmentDeleteRequestDto;
import kr.co.aim.domain.model.*;
import kr.co.aim.domain.repository.EquipmentRepository;
import kr.co.aim.infra.persistence.entity.EquipmentHistoryEntity;
import kr.co.aim.infra.persistence.mapper.EquipmentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor // final 필드에 대한 생성자를 자동으로 만들어줍니다. (DI)
@Slf4j
public class EquipmentService {
    private final EquipmentRepository equipmentRepository;
    private final EquipmentMapper equipmentMapper;
    private final HistoryService historyService;

    @Transactional(value = "mssqlTransactionManager")
    public Equipment save(Equipment equipment){
        return equipmentRepository.save(equipment);
    }

    @Transactional(value = "mssqlTransactionManager",readOnly = true)
    public Page<Equipment> findEquipmentByCondition(EquipmentSearchCondition condition, Pageable pageable){
        return equipmentRepository.findEquipmentByCondition(condition,pageable);
    }

    @Transactional(value = "mssqlTransactionManager",readOnly = true)
    public List<EquipmentHistory> findEquipmentHistoryByPeriod(LocalDateTime start, LocalDateTime end){
        return equipmentRepository.findEquipmentHistoryByPeriod(start, end);
    }

    @Transactional(value = "mssqlTransactionManager", readOnly = true)
    public Equipment findById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("조회할 Equipment ID가 유효하지 않습니다.");
        }
        Optional<Equipment> optional = equipmentRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("해당 Equipment가 존재하지 않습니다. ID: " + id);
        }
        return optional.get();
    }

    @Transactional(value = "mssqlTransactionManager")
    public Equipment createEquipment(EquipmentCreateRequestDto dto) {
        if (dto == null || dto.getEquipmentName() == null || dto.getEquipmentName().trim().isEmpty()) {
            throw new IllegalArgumentException("설비명은 필수 입력 항목입니다.");
        }
        String equipmentName = dto.getEquipmentName().trim();
        Optional<Equipment> existing = equipmentRepository.findByEquipmentName(equipmentName);
        if (existing.isPresent()) {
            throw new IllegalArgumentException("이미 존재하는 설비명입니다: " + equipmentName);
        }

        Long parentEquipmentId = parseOptionalLong(dto.getParentEquipmentId());
        Long productionOrderId = parseOptionalLong(dto.getProductionOrderId());

        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "EquipmentCreated";
        String eventUser = (dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto.getEventComment() != null)
                ? dto.getEventComment().trim() : "Equipment created";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        EquipmentCreateCommand command = EquipmentCreateCommand.builder()
                .transactionInfo(tx)
                .equipmentName(equipmentName)
                .parentEquipmentId(parentEquipmentId)
                .equipmentLevel(dto.getEquipmentLevel())
                .equipmentState(dto.getEquipmentState())
                .communicationState(dto.getCommunicationState())
                .loadingCount(dto.getLoadingCount())
                .processCount(dto.getProcessCount())
                .recipeName(dto.getRecipeName())
                .holdState(dto.getHoldState())
                .reasonCode(dto.getReasonCode())
                .resourceState(dto.getResourceState())
                .operationMode(dto.getOperationMode())
                .messageServiceAddress(dto.getMessageServiceAddress())
                .productionOrderId(productionOrderId)
                .build();

        Equipment saved = equipmentRepository.save(Equipment.create(command));
        EquipmentHistoryEntity historyEntity = equipmentMapper.toHistoryEntity(saved);
        historyService.saveHistory(historyEntity);
        return saved;
    }

    @Transactional(value = "mssqlTransactionManager")
    public Equipment updateEquipment(Long id, EquipmentUpdateRequestDto dto) {
        if (id == null || dto == null) {
            throw new IllegalArgumentException("수정할 Equipment ID 또는 정보가 유효하지 않습니다.");
        }
        Optional<Equipment> optional = equipmentRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("수정할 대상 Equipment가 존재하지 않습니다. ID: " + id);
        }

        Equipment equipment = optional.get();
        Long parentEquipmentId = parseOptionalLong(dto.getParentEquipmentId());
        Long productionOrderId = parseOptionalLong(dto.getProductionOrderId());

        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "EquipmentModified";
        String eventUser = (dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto.getEventComment() != null)
                ? dto.getEventComment().trim() : "Equipment modified";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        EquipmentUpdateCommand command = EquipmentUpdateCommand.builder()
                .transactionInfo(tx)
                .parentEquipmentId(parentEquipmentId)
                .equipmentLevel(dto.getEquipmentLevel())
                .equipmentState(dto.getEquipmentState())
                .communicationState(dto.getCommunicationState())
                .loadingCount(dto.getLoadingCount())
                .processCount(dto.getProcessCount())
                .recipeName(dto.getRecipeName())
                .holdState(dto.getHoldState())
                .reasonCode(dto.getReasonCode())
                .resourceState(dto.getResourceState())
                .operationMode(dto.getOperationMode())
                .messageServiceAddress(dto.getMessageServiceAddress())
                .productionOrderId(productionOrderId)
                .build();

        equipment.update(command);
        Equipment updated = equipmentRepository.save(equipment);
        EquipmentHistoryEntity historyEntity = equipmentMapper.toHistoryEntity(updated);
        historyService.saveHistory(historyEntity);
        return updated;
    }

    @Transactional(value = "mssqlTransactionManager")
    public void deleteEquipment(Long id, String eventUser, String eventComment) {
        if (id == null) {
            return;
        }
        Optional<Equipment> optional = equipmentRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("삭제할 대상 Equipment가 존재하지 않습니다. ID: " + id);
        }

        Equipment equipment = optional.get();
        String user = (eventUser != null && !eventUser.trim().isEmpty()) ? eventUser.trim() : "SYSTEM";
        String comment = (eventComment != null && !eventComment.trim().isEmpty()) ? eventComment.trim() : "Equipment deleted";
        TransactionInfo tx = TransactionInfo.now("EquipmentDeleted", user, comment);

        equipment.delete(tx);
        EquipmentHistoryEntity historyEntity = equipmentMapper.toHistoryEntity(equipment);
        historyService.saveHistory(historyEntity);

        equipmentRepository.deleteById(id);
    }

    @Transactional(value = "mssqlTransactionManager")
    public void deleteEquipments(List<Long> ids, EquipmentDeleteRequestDto dto) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        List<Equipment> targets = equipmentRepository.findAllById(ids);
        if (targets.isEmpty()) {
            return;
        }

        String eventName = (dto != null && dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "EquipmentDeleted";
        String eventUser = (dto != null && dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto != null && dto.getEventComment() != null && !dto.getEventComment().trim().isEmpty())
                ? dto.getEventComment().trim() : "Batch Equipments deleted";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        for (Equipment target : targets) {
            target.delete(tx);
            EquipmentHistoryEntity historyEntity = equipmentMapper.toHistoryEntity(target);
            historyService.saveHistory(historyEntity);
        }

        equipmentRepository.deleteAllByIdInBatch(ids);
    }

    private Long parseOptionalLong(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return Long.parseLong(value.trim());
    }

}