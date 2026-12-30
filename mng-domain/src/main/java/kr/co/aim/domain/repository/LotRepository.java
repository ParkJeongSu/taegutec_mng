package kr.co.aim.domain.repository;

import kr.co.aim.domain.repository.condition.LotHistorySearchCondition;
import kr.co.aim.domain.repository.condition.LotSearchCondition;
import kr.co.aim.domain.repository.dto.powder.LotResponse;
import kr.co.aim.domain.model.Carrier;
import kr.co.aim.domain.model.Lot;
import kr.co.aim.domain.model.LotHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface LotRepository {
    List<Lot> findAll();
    Optional<Lot> findById(Long id);
    Optional<LotResponse> findLotResponseById(Long id);
    Optional<Lot> findByLotName(String lotName);
    List<Lot> findByLotNameAndProductionStatusNot(String lotName, String productionStatus);
    Optional<Lot> findByLotNameAndCarrierName(String lotName,String carrierName);
    Optional<Lot> findByCarrierName(String carrierName);
    List<Lot> findByLotGroupName(String lotGroupName);
    List<Lot> findAllByCarrierName(String carrierName);
    List<Lot> findByOrderIdAndOrderLineNumber(String orderId, String orderLineNumber);
    List<Lot> findByMngKey(Long mngKey);
    Lot save(Lot mapping);
    void deleteById(Long id);
    void deleteAllByIdInBatch(List<Long> ids);
    List<LotHistory> findHistoryByPeriod(LocalDateTime start, LocalDateTime end);
    List<Lot> findByMantiRequestStateAndMantiRequestTimeBeforeAndMantiReplyTimeIsNull(
            String mantiRequestState,
            LocalDateTime thresholdTime
    );
    Page<LotResponse> findLotWithConditions(LotSearchCondition condition, Pageable pageable);
    Page<Carrier> findDistinctCarriersByLotConditions(LotSearchCondition condition, Pageable pageable);
    Page<LotHistory> findLotHistoryWithConditions(LotHistorySearchCondition condition, Pageable pageable);
    List<Lot> findByOrderIdAndOrderLineNumberAndProductionStatusIn(String orderId, String orderLineNumber,List<String> productionStatus);
    List<Lot> findLotForUnpacking(String lotName,String productionStatus ,String carrierType);
    List<Lot> findAllById(List<Long> ids);
}