package kr.co.aim.api.service;

import kr.co.aim.api.vo.port.TransportStateChangedVo;
import kr.co.aim.common.enums.*;
import kr.co.aim.common.record.TransactionInfo;
import kr.co.aim.domain.command.*;
import kr.co.aim.domain.model.Port;
import kr.co.aim.domain.model.PortDef;
import kr.co.aim.domain.repository.*;
import kr.co.aim.domain.repository.condition.PortSearchCondition;
import kr.co.aim.domain.repository.dto.PortDeleteRequestDto;
import kr.co.aim.domain.repository.dto.PortSaveRequestDto;
import kr.co.aim.infra.persistence.entity.PortHistoryEntity;
import kr.co.aim.infra.persistence.mapper.PortDefMapper;
import kr.co.aim.infra.persistence.mapper.PortMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor // final 필드에 대한 생성자를 자동으로 만들어줍니다. (DI)
@Slf4j
public class PortService {

    private final HistoryService historyService;
    private final PortRepository portRepository;
    private final PortMapper portMapper;

    /**
     * port 의 사용 타입 변경시 보고
     * @param vo 받은 메시지
     */
    @Transactional(value = "mssqlTransactionManager")
    public void transportStateChanged(TransportStateChangedVo vo) {
        PortTransportStateChangedCommand portCommand =
                PortTransportStateChangedCommand
                        .builder()
                        .transactionInfo(vo.getTx())
                        .portTransportStateName(PortTransportState.RESERVED_TO_LOAD.getValue())
                        .build();
        Port port = vo.getPort();
        port.transportStateChanged(portCommand);
        port = portRepository.save(port);
        PortHistoryEntity portHistoryEntity = portMapper.toHistoryEntity(port);
        historyService.saveHistory(portHistoryEntity);
    }


    @Transactional(value = "mssqlTransactionManager")
    public List<Port> findByTransportState(String transportState) {
        return portRepository.findByTransportState(transportState);
    }

    @Transactional(value = "mssqlTransactionManager")
    public List<Port> findEarliestPortPerWorkCenter(String transportState,List<String> detailPortType){
        return portRepository.findEarliestPortPerWorkCenter(transportState,detailPortType);
    }


    @Transactional(value = "mssqlTransactionManager")
    public Port save(Port port) {
        return portRepository.save(port);
    }

    @Transactional(value = "mssqlTransactionManager", readOnly = true)
    public Page<Port> findPortWithConditions(PortSearchCondition condition, Pageable pageable) {
        return portRepository.findPortWithConditions(condition, pageable);
    }

    @Transactional(value = "mssqlTransactionManager", readOnly = true)
    public Port findById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("조회할 Port ID가 유효하지 않습니다.");
        }
        Optional<Port> optional = portRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("해당 Port가 존재하지 않습니다. ID: " + id);
        }
        return optional.get();
    }

    @Transactional(value = "mssqlTransactionManager")
    public Port createPort(PortSaveRequestDto dto) {
        if (dto == null
                || dto.getEquipmentName() == null || dto.getEquipmentName().trim().isEmpty()
                || dto.getPortName() == null || dto.getPortName().trim().isEmpty()) {
            throw new IllegalArgumentException("설비명과 포트명은 필수 입력 항목입니다.");
        }
        String equipmentName = dto.getEquipmentName().trim();
        String portName = dto.getPortName().trim();
        Optional<Port> existing = portRepository.findByEquipmentNameAndPortName(equipmentName, portName);
        if (existing.isPresent()) {
            throw new IllegalArgumentException("이미 존재하는 설비/포트입니다: " + equipmentName + " / " + portName);
        }

        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "PortCreated";
        String eventUser = (dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto.getEventComment() != null)
                ? dto.getEventComment().trim() : "Port created";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        PortCreateCommand command = PortCreateCommand.builder()
                .transactionInfo(tx)
                .equipmentName(equipmentName)
                .portName(portName)
                .portType(dto.getPortType())
                .description(dto.getDescription())
                .connectedStocker(dto.getConnectedStocker())
                .transportMode(dto.getTransportMode())
                .portState(dto.getPortState())
                .resourceState(dto.getResourceState())
                .transportState(dto.getTransportState())
                .carrierName(dto.getCarrierName())
                .transportJobId(parseOptionalLong(dto.getTransportJobId()))
                .build();

        Port saved = portRepository.save(Port.create(command));
        PortHistoryEntity historyEntity = portMapper.toHistoryEntity(saved);
        historyService.saveHistory(historyEntity);
        return saved;
    }

    @Transactional(value = "mssqlTransactionManager")
    public Port updatePort(PortSaveRequestDto dto) {
        if (dto == null || dto.getId() == null || dto.getId().trim().isEmpty()) {
            throw new IllegalArgumentException("수정할 대상 Port ID가 누락되었습니다.");
        }
        Long id = Long.parseLong(dto.getId().trim());
        Optional<Port> optional = portRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("수정할 대상 Port가 없습니다. ID: " + dto.getId());
        }

        Port port = optional.get();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "PortModified";
        String eventUser = (dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto.getEventComment() != null)
                ? dto.getEventComment().trim() : "Port modified";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        PortUpdateCommand command = PortUpdateCommand.builder()
                .transactionInfo(tx)
                .portType(dto.getPortType())
                .description(dto.getDescription())
                .connectedStocker(dto.getConnectedStocker())
                .transportMode(dto.getTransportMode())
                .portState(dto.getPortState())
                .resourceState(dto.getResourceState())
                .transportState(dto.getTransportState())
                .carrierName(dto.getCarrierName())
                .transportJobId(parseOptionalLong(dto.getTransportJobId()))
                .build();

        port.update(command);
        Port updated = portRepository.save(port);
        PortHistoryEntity historyEntity = portMapper.toHistoryEntity(updated);
        historyService.saveHistory(historyEntity);
        return updated;
    }

    @Transactional(value = "mssqlTransactionManager")
    public void deletePort(Long id, String eventUser, String eventComment) {
        if (id == null) {
            return;
        }
        Optional<Port> optional = portRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("삭제할 대상 Port가 존재하지 않습니다. ID: " + id);
        }

        Port port = optional.get();
        String user = (eventUser != null && !eventUser.trim().isEmpty()) ? eventUser.trim() : "SYSTEM";
        String comment = (eventComment != null && !eventComment.trim().isEmpty()) ? eventComment.trim() : "Port deleted";
        TransactionInfo tx = TransactionInfo.now("PortDeleted", user, comment);

        port.delete(tx);
        PortHistoryEntity historyEntity = portMapper.toHistoryEntity(port);
        historyService.saveHistory(historyEntity);

        portRepository.deleteById(id);
    }

    @Transactional(value = "mssqlTransactionManager")
    public void deletePorts(List<Long> ids, PortDeleteRequestDto dto) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        List<Port> targets = portRepository.findAllById(ids);
        if (targets.isEmpty()) {
            return;
        }

        String eventName = (dto != null && dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "PortDeleted";
        String eventUser = (dto != null && dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto != null && dto.getEventComment() != null && !dto.getEventComment().trim().isEmpty())
                ? dto.getEventComment().trim() : "Batch Ports deleted";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        for (Port target : targets) {
            target.delete(tx);
            PortHistoryEntity historyEntity = portMapper.toHistoryEntity(target);
            historyService.saveHistory(historyEntity);
        }

        portRepository.deleteAllByIdInBatch(ids);
    }

    private Long parseOptionalLong(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return Long.parseLong(value.trim());
    }

}