package kr.co.aim.api.service;

import io.swagger.v3.oas.annotations.media.Schema;
import kr.co.aim.api.dto.powder.ShippingLot;
import kr.co.aim.api.dto.powder.ShippingRequestDto;
import kr.co.aim.common.enums.EventName;
import kr.co.aim.common.record.TransactionInfo;
import kr.co.aim.domain.command.LotHoldReleaseCommand;
import kr.co.aim.domain.command.LotShipCommand;
import kr.co.aim.domain.model.Lot;
import kr.co.aim.domain.repository.CarrierRepository;
import kr.co.aim.domain.repository.LotRepository;
import kr.co.aim.infra.persistence.entity.LotHistoryEntity;
import kr.co.aim.infra.persistence.mapper.CarrierMapper;
import kr.co.aim.infra.persistence.mapper.LotMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ShippingService {

    private final LotRepository lotRepository;
    private final LotMapper lotMapper;
    private final HistoryService historyService;

    @Transactional(value = "mssqlTransactionManager")
    public void ship(Long productionOrderId, ShippingRequestDto dto) {
        // lotList == size 0  or empty 는 전체 출하
        // lotList 있다면 부분 출하

        Long Id;
        try {
            Id = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            throw new RuntimeException("invalid lot id: " + dto.getProductionOrderId().trim());
        }

        List<ShippingLot> lotList = dto.getLotList();
        String carrierName = dto.getCarrierName();
        String eventUser = dto.getEventUser();
        String eventComment = dto.getEventComment();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : EventName.SHIP.getValue();
        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        if(ObjectUtils.isEmpty(lotList)){
            // 전체 출하
            List<Lot> lots = lotRepository.findAllByCarrierName(carrierName);
            for(Lot lot : lots){
                LotShipCommand command
                        = LotShipCommand
                        .builder()
                        .transactionInfo(tx)
                        .build();
                lot.ship(command);
                lot = lotRepository.save(lot);
                LotHistoryEntity historyEntity = lotMapper.toHistoryEntity(lot);
                historyService.saveHistory(historyEntity);
            }
        }
        else{
            //부분 출하
            for(ShippingLot shippingLot : lotList){
                Optional<Lot> optionalLot = lotRepository.findByLotName(shippingLot.getLotName());
                if(optionalLot.isEmpty()){
                    throw new RuntimeException("invalid lot name: " + shippingLot.getLotName());
                }
                Lot lot = optionalLot.get();
                LotShipCommand command
                        = LotShipCommand
                        .builder()
                        .transactionInfo(tx)
                        .build();
                lot.ship(command);
                lot = lotRepository.save(lot);
                LotHistoryEntity historyEntity = lotMapper.toHistoryEntity(lot);
                historyService.saveHistory(historyEntity);
            }
        }
    }
}
