package kr.co.aim.api.service;

import kr.co.aim.common.enums.EventName;
import kr.co.aim.domain.repository.dto.EquipmentDefDeleteRequestDto;
import kr.co.aim.domain.repository.dto.EquipmentDefSaveRequestDto;
import kr.co.aim.domain.repository.condition.EquipmentDefSearchCondition;
import kr.co.aim.common.record.TransactionInfo;
import kr.co.aim.domain.command.EquipmentDefCreateCommand;
import kr.co.aim.domain.command.EquipmentDefUpdateCommand;
import kr.co.aim.domain.model.EquipmentDef;
import kr.co.aim.domain.repository.EquipmentDefRepository;
import kr.co.aim.infra.persistence.entity.EquipmentDefHistoryEntity;
import kr.co.aim.infra.persistence.mapper.EquipmentDefMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;


@Service
@RequiredArgsConstructor
@Slf4j
public class EquipmentDefService {

    private final EquipmentDefRepository equipmentDefRepository;
    private final EquipmentDefMapper equipmentDefMapper;
    private final HistoryService historyService;

    @Transactional(value = "mssqlTransactionManager")
    public EquipmentDef createEquipmentDef(EquipmentDefSaveRequestDto dto) {
        Optional<EquipmentDef> existing = equipmentDefRepository.findByEquipmentName(dto.getEquipmentName());
        if (existing.isPresent()) {
            throw new IllegalArgumentException("이미 존재하는 Equipment Name입니다: " + dto.getEquipmentName());
        }
        TransactionInfo tx = TransactionInfo.now(EventName.CREATED.getValue(), dto.getEventUser(), dto.getEventComment());
        EquipmentDefCreateCommand command = EquipmentDefCreateCommand.builder()
                .transactionInfo(tx)
                .equipmentName(dto.getEquipmentName())
                .factoryName(dto.getFactoryName())
                .description(dto.getDescription())
                .equipmentType(dto.getEquipmentType())
                .equipmentGroupName(dto.getEquipmentGroupName())
                .detailEquipmentType(dto.getDetailEquipmentType())
                .vendorId(dto.getVendorId())
                .modelId(dto.getModelId())
                .processCapacity(dto.getProcessCapacity())
                .containerType(dto.getContainerType())
                .plcType(dto.getPlcType())
                .routeKey(dto.getRouteKey())
                .serverName(dto.getServerName())
                .checkOutState(dto.getCheckOutState())
                .checkOutTime(dto.getCheckOutTime())
                .checkOutUser(dto.getCheckOutUser())
                .dataState(dto.getDataState())
                .localNo(dto.getLocalNo())
                .build();
        EquipmentDef equipmentDef = equipmentDefRepository.save(EquipmentDef.create(command));
        EquipmentDefHistoryEntity historyEntity = equipmentDefMapper.toHistoryEntity(equipmentDef);
        historyService.saveHistory(historyEntity);
        return equipmentDef;
    }

    @Transactional(value = "mssqlTransactionManager")
    public Page<EquipmentDef> findEquipmentDefWithConditions(EquipmentDefSearchCondition condition, Pageable pageable) {
        return equipmentDefRepository.findEquipmentDefWithConditions(condition, pageable);
    }

    @Transactional(value = "mssqlTransactionManager")
    public EquipmentDef findById(Long id) {
        Optional<EquipmentDef> optional = equipmentDefRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("해당 설비 기준정보가 존재하지 않습니다. ID: " + id);
        }
        return optional.get();
    }

    @Transactional(value = "mssqlTransactionManager")
    public EquipmentDef updateEquipmentDef(EquipmentDefSaveRequestDto dto) {
        if (dto.getId() == null || dto.getId().trim().isEmpty()) {
            throw new IllegalArgumentException("수정할 대상 설비 기준정보 ID가 누락되었습니다.");
        }
        Long id = Long.parseLong(dto.getId().trim());
        Optional<EquipmentDef> optional = equipmentDefRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("수정할 대상 설비 기준정보가 없습니다. ID: " + dto.getId());
        }

        EquipmentDef equipmentDef = optional.get();
        TransactionInfo tx = TransactionInfo.now(EventName.UPDATED.getValue(), dto.getEventUser(), dto.getEventComment());
        EquipmentDefUpdateCommand command = EquipmentDefUpdateCommand.builder()
                .transactionInfo(tx)
                .factoryName(dto.getFactoryName())
                .description(dto.getDescription())
                .equipmentType(dto.getEquipmentType())
                .equipmentGroupName(dto.getEquipmentGroupName())
                .detailEquipmentType(dto.getDetailEquipmentType())
                .vendorId(dto.getVendorId())
                .modelId(dto.getModelId())
                .processCapacity(dto.getProcessCapacity())
                .containerType(dto.getContainerType())
                .plcType(dto.getPlcType())
                .routeKey(dto.getRouteKey())
                .serverName(dto.getServerName())
                .checkOutState(dto.getCheckOutState())
                .checkOutTime(dto.getCheckOutTime())
                .checkOutUser(dto.getCheckOutUser())
                .dataState(dto.getDataState())
                .localNo(dto.getLocalNo())
                .build();

        equipmentDef.update(command);
        equipmentDef = equipmentDefRepository.save(equipmentDef);
        EquipmentDefHistoryEntity historyEntity = equipmentDefMapper.toHistoryEntity(equipmentDef);
        historyService.saveHistory(historyEntity);
        return equipmentDef;
    }

    @Transactional(value = "mssqlTransactionManager")
    public void deleteEquipmentDefs(List<Long> ids, EquipmentDefDeleteRequestDto dto) {
        if (ids == null || ids.isEmpty()) return;

        List<EquipmentDef> targets = equipmentDefRepository.findAllById(ids);
        if (targets.isEmpty()) return;

        String eventName = (dto != null && dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : EventName.REMOVED.getValue();
        String eventUser = (dto != null && dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto != null && dto.getEventComment() != null && !dto.getEventComment().trim().isEmpty())
                ? dto.getEventComment().trim() : "";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        for (EquipmentDef target : targets) {
            target.delete(tx);
            EquipmentDefHistoryEntity historyEntity = equipmentDefMapper.toHistoryEntity(target);
            historyService.saveHistory(historyEntity);
        }

        equipmentDefRepository.deleteAllByIdInBatch(ids);
    }
}
