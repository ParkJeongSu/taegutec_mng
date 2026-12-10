package kr.co.aim.api.service;

import kr.co.aim.common.record.TransactionInfo;
import kr.co.aim.domain.repository.condition.LotGroupSearchCondition;
import kr.co.aim.domain.model.LotGroup;
import kr.co.aim.domain.repository.LotGroupRepository;
import kr.co.aim.domain.repository.dto.LotGroupDeleteRequestDto;
import kr.co.aim.infra.persistence.entity.LotGroupHistoryEntity;
import kr.co.aim.infra.persistence.mapper.LotGroupMapper;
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
public class LotGroupService {

    private final LotGroupRepository lotGroupRepository;
    private final LotGroupMapper lotGroupMapper;
    private final HistoryService historyService;

    @Transactional(value = "mssqlTransactionManager")
    public LotGroup save(LotGroup lot) {
        return lotGroupRepository.save(lot);
    }

    @Transactional(value = "mssqlTransactionManager", readOnly = true)
    public LotGroup findById(Long id) {
        Optional<LotGroup> optional = lotGroupRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("해당 LotGroup 기준정보가 존재하지 않습니다. ID: " + id);
        }
        return optional.get();
    }

    @Transactional(value = "mssqlTransactionManager", readOnly = true)
    public Page<LotGroup> findLotGroupWithConditions(LotGroupSearchCondition condition, Pageable pageable) {
        return lotGroupRepository.findLotGroupWithConditions(condition, pageable);
    }

    @Transactional(value = "mssqlTransactionManager")
    public void deleteLotGroups(List<Long> ids, LotGroupDeleteRequestDto dto) {
        if (ids == null || ids.isEmpty()) return;

        List<LotGroup> targets = lotGroupRepository.findAllById(ids);
        if (targets.isEmpty()) return;

        String eventName = (dto != null && dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "LotGroupDeleted";
        String eventUser = (dto != null && dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto != null && dto.getEventComment() != null && !dto.getEventComment().trim().isEmpty())
                ? dto.getEventComment().trim() : "Batch LotGroups deleted";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        for (LotGroup target : targets) {
            target.delete(tx);
            LotGroupHistoryEntity historyEntity = lotGroupMapper.toHistoryEntity(target);
            historyService.saveHistory(historyEntity);
        }

        lotGroupRepository.deleteAllByIdInBatch(ids);
    }

}