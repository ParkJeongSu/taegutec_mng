package kr.co.aim.api.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import kr.co.aim.api.dto.CarrierCreateRequestDto;
import kr.co.aim.api.dto.CarrierHoldRequestDto;
import kr.co.aim.api.dto.CarrierReleaseRequestDto;
import kr.co.aim.api.dto.CarrierScrapRequestDto;
import kr.co.aim.api.dto.CarrierUnScrapRequestDto;
import kr.co.aim.api.dto.CarrierUpdateRequestDto;
import kr.co.aim.common.enums.EventName;
import kr.co.aim.common.record.TransactionInfo;
import kr.co.aim.domain.command.*;
import kr.co.aim.domain.repository.condition.CarrierLotSearchCondition;
import kr.co.aim.domain.repository.condition.CarrierSearchCondition;
import kr.co.aim.domain.repository.dto.CarrierDeleteRequestDto;
import kr.co.aim.domain.repository.dto.CarrierLotSearchResultDto;
import kr.co.aim.domain.model.*;
import kr.co.aim.domain.repository.*;
import kr.co.aim.infra.persistence.entity.CarrierHistoryEntity;
import kr.co.aim.infra.persistence.mapper.CarrierMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor // final 필드에 대한 생성자를 자동으로 만들어줍니다. (DI)
@Slf4j
public class CarrierService {

    private final CarrierRepository carrierRepository;
    private final CarrierMapper carrierMapper;
    private final HistoryService historyService;
    private final ObjectMapper objectMapper;

    @Transactional(value = "mssqlTransactionManager")
    public Optional<Carrier> findByCarrierName(String carrierName){
        return carrierRepository.findByCarrierName(carrierName);
    }

    @Transactional(value = "mssqlTransactionManager")
    public Page<Carrier> findCarrierByCondition(CarrierSearchCondition condition,Pageable pageable){
        return carrierRepository.findCarrierByCondition(condition,pageable);
    }

    @Transactional(value = "mssqlTransactionManager")
    public Page<CarrierLotSearchResultDto> findCarrierLotByCondition(CarrierLotSearchCondition condition, Pageable pageable){
        return carrierRepository.findCarrierLotByCondition(condition,pageable);
    }

    @Transactional(value = "mssqlTransactionManager")
    public List<Carrier> findByQuantityAndCarrierType(BigDecimal quantity, String carrierType){
        return carrierRepository.findByQuantityAndCarrierType(quantity,carrierType);
    }

    @Transactional(value = "mssqlTransactionManager")
    public Carrier save(Carrier carrier){
        return carrierRepository.save(carrier);
    }


    @Transactional(value = "mssqlTransactionManager")
    public void deleteAllCarriersByIdInBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return; // 삭제할 ID가 없으면 아무 작업도 하지 않음
        }
        // 여러 건을 삭제할 때는 이 메서드가 성능상 가장 효율적입니다.
        // DELETE ... WHERE id IN (...) 쿼리를 한 번에 실행합니다.
        carrierRepository.deleteAllByIdInBatch(ids);
    }

    @Transactional(value = "mssqlTransactionManager")
    public List<Carrier> findCarriersForEmptyContainer (String cleanState,
                                                        String transportState,
                                                        String transportJobId,
                                                        String useState,
                                                        Integer quantity,
                                                        List<String> containerTypes){
        return carrierRepository.findCarriersForEmptyContainer(
                cleanState,
                transportState,
                transportJobId,
                useState,
                quantity,
                containerTypes
        );
    }

    @Transactional(value = "mssqlTransactionManager", readOnly = true)
    public Carrier findById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("조회할 Carrier ID가 유효하지 않습니다.");
        }
        Optional<Carrier> optional = carrierRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("해당 Carrier가 존재하지 않습니다. ID: " + id);
        }
        return optional.get();
    }

    @Transactional(value = "mssqlTransactionManager")
    public Carrier createCarrier(CarrierCreateRequestDto dto) {
        if (dto == null || dto.getCarrierName() == null || dto.getCarrierName().trim().isEmpty()) {
            throw new IllegalArgumentException("Carrier 이름은 필수 입력 항목입니다.");
        }
        String carrierName = dto.getCarrierName().trim();
        Optional<Carrier> existing = carrierRepository.findByCarrierName(carrierName);
        if (existing.isPresent()) {
            throw new IllegalArgumentException("이미 존재하는 Carrier 이름입니다: " + carrierName);
        }

        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "CarrierCreated";
        String eventUser = (dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto.getEventComment() != null)
                ? dto.getEventComment().trim() : "Carrier created";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        CarrierCreateCommand command = CarrierCreateCommand.builder()
                .transactionInfo(tx)
                .carrierName(carrierName)
                .carrierDefName(dto.getCarrierDefName())
                .carrierState(dto.getCarrierState())
                .equipmentName(dto.getEquipmentName())
                .portName(dto.getPortName())
                .zoneName(dto.getZoneName())
                .positionTypeName(dto.getPositionTypeName())
                .positionName(dto.getPositionName())
                .capacity(dto.getCapacity())
                .cleanState(dto.getCleanState())
                .transportState(dto.getTransportState())
                .transportJobId(dto.getTransportJobId())
                .holdState(dto.getHoldState())
                .reasonCode(dto.getReasonCode())
                .useState(dto.getUseState())
                .useCount(dto.getUseCount())
                .useCountPerClean(dto.getUseCountPerClean())
                .cleanCount(dto.getCleanCount())
                .quantity(dto.getQuantity())
                .galQuantity(dto.getGalQuantity())
                .lastCleanTime(dto.getLastCleanTime())
                .createTime(dto.getCreateTime() != null ? dto.getCreateTime() : tx.eventTime())
                .inboundTime(dto.getInboundTime())
                .outboundTime(dto.getOutboundTime())
                .containerType(dto.getContainerType())
                .build();

        Carrier saved = carrierRepository.save(Carrier.create(command));
        CarrierHistoryEntity historyEntity = carrierMapper.toHistoryEntity(saved);
        historyService.saveHistory(historyEntity);
        return saved;
    }

    @Transactional(value = "mssqlTransactionManager")
    public Carrier updateCarrier(Long id, CarrierUpdateRequestDto dto) {
        if (id == null || dto == null) {
            throw new IllegalArgumentException("수정할 Carrier ID 또는 정보가 유효하지 않습니다.");
        }
        Optional<Carrier> optional = carrierRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("수정할 대상 Carrier가 존재하지 않습니다. ID: " + id);
        }

        Carrier carrier = optional.get();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "CarrierModified";
        String eventUser = (dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto.getEventComment() != null)
                ? dto.getEventComment().trim() : "Carrier modified";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        CarrierUpdateCommand command = CarrierUpdateCommand.builder()
                .transactionInfo(tx)
                .carrierDefName(dto.getCarrierDefName())
                .carrierState(dto.getCarrierState())
                .equipmentName(dto.getEquipmentName())
                .portName(dto.getPortName())
                .zoneName(dto.getZoneName())
                .positionTypeName(dto.getPositionTypeName())
                .positionName(dto.getPositionName())
                .capacity(dto.getCapacity())
                .cleanState(dto.getCleanState())
                .transportState(dto.getTransportState())
                .transportJobId(dto.getTransportJobId())
                .holdState(dto.getHoldState())
                .reasonCode(dto.getReasonCode())
                .useState(dto.getUseState())
                .useCount(dto.getUseCount())
                .useCountPerClean(dto.getUseCountPerClean())
                .cleanCount(dto.getCleanCount())
                .quantity(dto.getQuantity())
                .galQuantity(dto.getGalQuantity())
                .lastCleanTime(dto.getLastCleanTime())
                .inboundTime(dto.getInboundTime())
                .outboundTime(dto.getOutboundTime())
                .containerType(dto.getContainerType())
                .build();

        carrier.update(command);
        Carrier updated = carrierRepository.save(carrier);
        CarrierHistoryEntity historyEntity = carrierMapper.toHistoryEntity(updated);
        historyService.saveHistory(historyEntity);
        return updated;
    }

    @Transactional(value = "mssqlTransactionManager")
    public void deleteCarrier(Long id, String eventUser, String eventComment) {
        if (id == null) {
            return;
        }
        Optional<Carrier> optional = carrierRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("삭제할 대상 Carrier가 존재하지 않습니다. ID: " + id);
        }

        Carrier carrier = optional.get();
        String user = (eventUser != null && !eventUser.trim().isEmpty()) ? eventUser.trim() : "SYSTEM";
        String comment = (eventComment != null && !eventComment.trim().isEmpty()) ? eventComment.trim() : "Carrier deleted";
        TransactionInfo tx = TransactionInfo.now("CarrierDeleted", user, comment);

        carrier.delete(tx);
        CarrierHistoryEntity historyEntity = carrierMapper.toHistoryEntity(carrier);
        historyService.saveHistory(historyEntity);

        carrierRepository.deleteById(id);
    }

    @Transactional(value = "mssqlTransactionManager")
    public void deleteCarriers(List<Long> ids, CarrierDeleteRequestDto dto) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        List<Carrier> targets = carrierRepository.findAllById(ids);
        if (targets.isEmpty()) {
            return;
        }

        String eventName = (dto != null && dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "CarrierDeleted";
        String eventUser = (dto != null && dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto != null && dto.getEventComment() != null && !dto.getEventComment().trim().isEmpty())
                ? dto.getEventComment().trim() : "Batch Carriers deleted";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        for (Carrier target : targets) {
            target.delete(tx);
            CarrierHistoryEntity historyEntity = carrierMapper.toHistoryEntity(target);
            historyService.saveHistory(historyEntity);
        }

        carrierRepository.deleteAllByIdInBatch(ids);
    }

    @Transactional(value = "mssqlTransactionManager")
    public void scrapCarrier(Long id, CarrierScrapRequestDto dto) {
        // Carrier 조회
        // Carrier Scrap 처리

        Long carrierId;
        try {
            carrierId = Long.parseLong(dto.getId().trim());
        } catch (NumberFormatException e) {
            throw new RuntimeException("invalid Carrier id: " + dto.getId().trim());
        }
        String eventUser = dto.getEventUser();
        String eventComment = dto.getEventComment();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : EventName.SCRAP.getValue();
        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        Optional<Carrier> optionalCarrier = carrierRepository.findById(carrierId);
        if(optionalCarrier.isEmpty()){
            throw new RuntimeException("Carrier not found. ID: " + carrierId);
        }
        Carrier carrier = optionalCarrier.get();

        ScrapCommand command =
                ScrapCommand
                        .builder()
                        .transactionInfo(tx)
                        .build();

        carrier.scrap(command);
        carrier = carrierRepository.save(carrier);
        CarrierHistoryEntity historyEntity = carrierMapper.toHistoryEntity(carrier);
        historyService.saveHistory(historyEntity);

    }

    @Transactional(value = "mssqlTransactionManager")
    public void unScrapCarrier(Long id, CarrierUnScrapRequestDto dto) {
        // Carrier 조회
        // Carrier UnScrap 처리

        Long carrierId;
        try {
            carrierId = Long.parseLong(dto.getId().trim());
        } catch (NumberFormatException e) {
            throw new RuntimeException("invalid Carrier id: " + dto.getId().trim());
        }
        String eventUser = dto.getEventUser();
        String eventComment = dto.getEventComment();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : EventName.UN_SCRAP.getValue();
        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        Optional<Carrier> optionalCarrier = carrierRepository.findById(carrierId);
        if(optionalCarrier.isEmpty()){
            throw new RuntimeException("Carrier not found. ID: " + carrierId);
        }
        Carrier carrier = optionalCarrier.get();

        UnScrapCommand command =
                UnScrapCommand
                        .builder()
                        .transactionInfo(tx)
                        .build();

        carrier.unScrap(command);
        carrier = carrierRepository.save(carrier);
        CarrierHistoryEntity historyEntity = carrierMapper.toHistoryEntity(carrier);
        historyService.saveHistory(historyEntity);
    }

    @Transactional(value = "mssqlTransactionManager")
    public void holdCarrier(Long id, CarrierHoldRequestDto dto) {
        // Carrier 조회
        // Carrier hold 처리

        Long carrierId;
        try {
            carrierId = Long.parseLong(dto.getId().trim());
        } catch (NumberFormatException e) {
            throw new RuntimeException("invalid Carrier id: " + dto.getId().trim());
        }
        String eventUser = dto.getEventUser();
        String eventComment = dto.getEventComment();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : EventName.HOLD.getValue();
        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        Optional<Carrier> optionalCarrier = carrierRepository.findById(carrierId);
        if(optionalCarrier.isEmpty()){
            throw new RuntimeException("Carrier not found. ID: " + carrierId);
        }
        Carrier carrier = optionalCarrier.get();

        HoldCommand command =
                HoldCommand
                        .builder()
                        .transactionInfo(tx)
                        .build();

        carrier.hold(command);
        carrier = carrierRepository.save(carrier);
        CarrierHistoryEntity historyEntity = carrierMapper.toHistoryEntity(carrier);
        historyService.saveHistory(historyEntity);
    }

    @Transactional(value = "mssqlTransactionManager")
    public void releaseCarrier(Long id, CarrierReleaseRequestDto dto) {
        // Carrier 조회
        // Carrier hold 처리

        Long carrierId;
        try {
            carrierId = Long.parseLong(dto.getId().trim());
        } catch (NumberFormatException e) {
            throw new RuntimeException("invalid Carrier id: " + dto.getId().trim());
        }
        String eventUser = dto.getEventUser();
        String eventComment = dto.getEventComment();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : EventName.HOLD_RELEASE.getValue();
        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        Optional<Carrier> optionalCarrier = carrierRepository.findById(carrierId);
        if(optionalCarrier.isEmpty()){
            throw new RuntimeException("Carrier not found. ID: " + carrierId);
        }
        Carrier carrier = optionalCarrier.get();

        HoldReleaseCommand command =
                HoldReleaseCommand
                        .builder()
                        .transactionInfo(tx)
                        .build();

        carrier.holdRelease(command);
        carrier = carrierRepository.save(carrier);
        CarrierHistoryEntity historyEntity = carrierMapper.toHistoryEntity(carrier);
        historyService.saveHistory(historyEntity);
    }

}