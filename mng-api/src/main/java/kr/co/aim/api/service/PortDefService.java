package kr.co.aim.api.service;

import jdk.jfr.Event;
import kr.co.aim.common.enums.EventName;
import kr.co.aim.domain.repository.dto.PortDefDeleteRequestDto;
import kr.co.aim.domain.repository.dto.PortDefSaveRequestDto;
import kr.co.aim.domain.repository.condition.PortDefSearchCondition;
import kr.co.aim.common.record.TransactionInfo;
import kr.co.aim.domain.command.PortDefCreateCommand;
import kr.co.aim.domain.command.PortDefUpdateCommand;
import kr.co.aim.domain.model.PortDef;
import kr.co.aim.domain.repository.PortDefRepository;
import kr.co.aim.infra.persistence.entity.PortDefHistoryEntity;
import kr.co.aim.infra.persistence.mapper.PortDefMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;


import lombok.extern.slf4j.Slf4j;


@Service
@RequiredArgsConstructor
@Slf4j
public class PortDefService {

    private final PortDefRepository portDefRepository;
    private final PortDefMapper portDefMapper;
    private final HistoryService historyService;

    @Transactional(value = "mssqlTransactionManager")
    public PortDef save(PortDef portDef) {
        return portDefRepository.save(portDef);
    }

    @Transactional(value = "mssqlTransactionManager")
    public PortDef createPortDef(PortDefSaveRequestDto dto) {
        Optional<PortDef> existing = portDefRepository.findByEquipmentNameAndPortName(dto.getEquipmentName(), dto.getPortName());
        if (existing.isPresent()) {
            throw new IllegalArgumentException("해당 설비에 이미 존재하는 Port Name입니다: " + dto.getEquipmentName() + " - " + dto.getPortName());
        }
        TransactionInfo tx = TransactionInfo.now(EventName.CREATED.getValue(), dto.getEventUser(), dto.getEventComment());
        PortDefCreateCommand command = PortDefCreateCommand.builder()
                .transactionInfo(tx)
                .equipmentName(dto.getEquipmentName())
                .portName(dto.getPortName())
                .factoryName(dto.getFactoryName())
                .portNumber(dto.getPortNumber())
                .description(dto.getDescription())
                .transportMode(dto.getTransportMode())
                .portType(dto.getPortType())
                .detailPortType(dto.getDetailPortType())
                .portUseType(dto.getPortUseType())
                .portRoleType(dto.getPortRoleType())
                .workCenterName(dto.getWorkCenterName())
                .locationId(dto.getLocationId())
                .connectedEquipmentName(dto.getConnectedEquipmentName())
                .connectedPortName(dto.getConnectedPortName())
                .checkOutState(dto.getCheckOutState())
                .checkOutTime(dto.getCheckOutTime())
                .checkOutUser(dto.getCheckOutUser())
                .dataState(dto.getDataState())
                .build();
        PortDef portDef = portDefRepository.save(PortDef.create(command));
        PortDefHistoryEntity historyEntity = portDefMapper.toHistoryEntity(portDef);
        historyService.saveHistory(historyEntity);
        return portDef;
    }

    @Transactional(value = "mssqlTransactionManager")
    public Page<PortDef> findPortDefWithConditions(PortDefSearchCondition condition, Pageable pageable) {
        return portDefRepository.findPortDefWithConditions(condition, pageable);
    }

    @Transactional(value = "mssqlTransactionManager")
    public PortDef findById(Long id) {
        Optional<PortDef> optional = portDefRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("해당 포트 기준정보가 존재하지 않습니다. ID: " + id);
        }
        return optional.get();
    }

    @Transactional(value = "mssqlTransactionManager")
    public PortDef updatePortDef(PortDefSaveRequestDto dto) {
        if (dto.getId() == null || dto.getId().trim().isEmpty()) {
            throw new IllegalArgumentException("수정할 대상 포트 기준정보 ID가 누락되었습니다.");
        }
        Long id = Long.parseLong(dto.getId().trim());
        Optional<PortDef> optional = portDefRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("수정할 대상 포트 기준정보가 없습니다. ID: " + dto.getId());
        }

        PortDef portDef = optional.get();
        TransactionInfo tx = TransactionInfo.now(EventName.UPDATED.getValue(), dto.getEventUser(), dto.getEventComment());
        PortDefUpdateCommand command = PortDefUpdateCommand.builder()
                .transactionInfo(tx)
                .factoryName(dto.getFactoryName())
                .portNumber(dto.getPortNumber())
                .description(dto.getDescription())
                .transportMode(dto.getTransportMode())
                .portType(dto.getPortType())
                .detailPortType(dto.getDetailPortType())
                .portUseType(dto.getPortUseType())
                .portRoleType(dto.getPortRoleType())
                .workCenterName(dto.getWorkCenterName())
                .locationId(dto.getLocationId())
                .connectedEquipmentName(dto.getConnectedEquipmentName())
                .connectedPortName(dto.getConnectedPortName())
                .checkOutState(dto.getCheckOutState())
                .checkOutTime(dto.getCheckOutTime())
                .checkOutUser(dto.getCheckOutUser())
                .dataState(dto.getDataState())
                .build();

        portDef.update(command);
        portDef = portDefRepository.save(portDef);
        PortDefHistoryEntity historyEntity = portDefMapper.toHistoryEntity(portDef);
        historyService.saveHistory(historyEntity);
        return portDef;
    }

    @Transactional(value = "mssqlTransactionManager")
    public void deletePortDefs(List<Long> ids, PortDefDeleteRequestDto dto) {
        if (ids == null || ids.isEmpty()) return;

        List<PortDef> targets = portDefRepository.findAllById(ids);
        if (targets.isEmpty()) return;

        String eventName = (dto != null && dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : EventName.REMOVED.getValue();
        String eventUser = (dto != null && dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto != null && dto.getEventComment() != null && !dto.getEventComment().trim().isEmpty())
                ? dto.getEventComment().trim() : "";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        for (PortDef target : targets) {
            target.delete(tx);
            PortDefHistoryEntity historyEntity = portDefMapper.toHistoryEntity(target);
            historyService.saveHistory(historyEntity);
        }

        portDefRepository.deleteAllByIdInBatch(ids);
    }

}
