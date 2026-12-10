package kr.co.aim.api.service;

import kr.co.aim.domain.repository.dto.EquipmentGroupDefDeleteRequestDto;
import kr.co.aim.domain.repository.dto.EquipmentGroupDefSaveRequestDto;
import kr.co.aim.domain.repository.condition.EquipmentGroupDefSearchCondition;
import kr.co.aim.common.enums.EventName;
import kr.co.aim.common.record.TransactionInfo;
import kr.co.aim.domain.command.EquipmentGroupDefCreateCommand;
import kr.co.aim.domain.command.EquipmentGroupDefUpdateCommand;
import kr.co.aim.domain.model.EquipmentGroupDef;
import kr.co.aim.domain.repository.EquipmentGroupDefRepository;
import kr.co.aim.infra.persistence.entity.EquipmentGroupDefHistoryEntity;
import kr.co.aim.infra.persistence.mapper.EquipmentGroupDefMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class EquipmentGroupDefService {
    private final EquipmentGroupDefRepository equipmentGroupDefRepository;
    private final EquipmentGroupDefMapper equipmentGroupDefMapper;
    private final HistoryService historyService;

    @Transactional(value = "mssqlTransactionManager")
    public EquipmentGroupDef createEquipmentGroupDef(EquipmentGroupDefSaveRequestDto dto) {
        Optional<EquipmentGroupDef> existing = equipmentGroupDefRepository.findByEquipmentGroupName(dto.getEquipmentGroupName());
        if (existing.isPresent()) {
            throw new IllegalArgumentException("이미 존재하는 Equipment Group Name입니다: " + dto.getEquipmentGroupName());
        }
        TransactionInfo tx = TransactionInfo.now(EventName.CREATED.getValue(), dto.getEventUser(), dto.getEventComment());
        EquipmentGroupDefCreateCommand command = EquipmentGroupDefCreateCommand.builder()
                .transactionInfo(tx)
                .equipmentGroupName(dto.getEquipmentGroupName())
                .description(dto.getDescription())
                .checkOutState(dto.getCheckOutState())
                .checkOutTime(dto.getCheckOutTime())
                .checkOutUser(dto.getCheckOutUser())
                .dataState(dto.getDataState())
                .build();

        EquipmentGroupDef equipmentGroupDef = equipmentGroupDefRepository.save(EquipmentGroupDef.create(command));
        EquipmentGroupDefHistoryEntity historyEntity = equipmentGroupDefMapper.toHistoryEntity(equipmentGroupDef);
        historyService.saveHistory(historyEntity);
        return equipmentGroupDef;
    }

    @Transactional(value = "mssqlTransactionManager")
    public Page<EquipmentGroupDef> findEquipmentGroupDefWithConditions(EquipmentGroupDefSearchCondition condition, Pageable pageable) {
        return equipmentGroupDefRepository.findEquipmentGroupDefWithConditions(condition, pageable);
    }

    @Transactional(value = "mssqlTransactionManager")
    public EquipmentGroupDef findById(Long id) {
        Optional<EquipmentGroupDef> optional = equipmentGroupDefRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("해당 설비그룹 기준정보가 존재하지 않습니다. ID: " + id);
        }
        return optional.get();
    }

    @Transactional(value = "mssqlTransactionManager")
    public EquipmentGroupDef updateEquipmentGroupDef(EquipmentGroupDefSaveRequestDto dto) {
        if (dto.getId() == null || dto.getId().trim().isEmpty()) {
            throw new IllegalArgumentException("수정할 대상 설비그룹 기준정보 ID가 누락되었습니다.");
        }
        Long id = Long.parseLong(dto.getId().trim());
        Optional<EquipmentGroupDef> optional = equipmentGroupDefRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("수정할 대상 설비그룹 기준정보가 없습니다. ID: " + dto.getId());
        }

        EquipmentGroupDef equipmentGroupDef = optional.get();
        TransactionInfo tx = TransactionInfo.now(EventName.UPDATED.getValue(), dto.getEventUser(), dto.getEventComment());
        EquipmentGroupDefUpdateCommand command = EquipmentGroupDefUpdateCommand.builder()
                .transactionInfo(tx)
                .description(dto.getDescription())
                .checkOutState(dto.getCheckOutState())
                .checkOutTime(dto.getCheckOutTime())
                .checkOutUser(dto.getCheckOutUser())
                .dataState(dto.getDataState())
                .build();

        equipmentGroupDef.update(command);
        equipmentGroupDef = equipmentGroupDefRepository.save(equipmentGroupDef);
        EquipmentGroupDefHistoryEntity historyEntity = equipmentGroupDefMapper.toHistoryEntity(equipmentGroupDef);
        historyService.saveHistory(historyEntity);
        return equipmentGroupDef;
    }

    @Transactional(value = "mssqlTransactionManager")
    public void deleteEquipmentGroupDefs(List<Long> ids, EquipmentGroupDefDeleteRequestDto dto) {
        if (ids == null || ids.isEmpty()) return;

        List<EquipmentGroupDef> targets = equipmentGroupDefRepository.findAllById(ids);
        if (targets.isEmpty()) return;

        String eventName = (dto != null && dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "EquipmentGroupDefDeleted";
        String eventUser = (dto != null && dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto != null && dto.getEventComment() != null && !dto.getEventComment().trim().isEmpty())
                ? dto.getEventComment().trim() : "Batch EquipmentGroupDefs deleted";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        for (EquipmentGroupDef target : targets) {
            target.delete(tx);
            EquipmentGroupDefHistoryEntity historyEntity = equipmentGroupDefMapper.toHistoryEntity(target);
            historyService.saveHistory(historyEntity);
        }

        equipmentGroupDefRepository.deleteAllByIdInBatch(ids);
    }
}