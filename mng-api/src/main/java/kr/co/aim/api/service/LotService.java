package kr.co.aim.api.service;

import kr.co.aim.common.record.TransactionInfo;
import kr.co.aim.domain.repository.condition.LotSearchCondition;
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
    public Page<Lot> findLotWithConditions(LotSearchCondition condition, Pageable pageable) {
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
}