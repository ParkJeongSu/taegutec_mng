package kr.co.aim.api.service;

import kr.co.aim.api.dto.LotGroupCreateRequestDto;
import kr.co.aim.api.dto.LotGroupUpdateRequestDto;
import kr.co.aim.common.record.TransactionInfo;
import kr.co.aim.domain.command.LotGroupCreateCommand;
import kr.co.aim.domain.command.LotGroupUpdateCommand;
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

    @Transactional(value = "mssqlTransactionManager")
    public LotGroup createLotGroup(LotGroupCreateRequestDto dto) {
        if (dto == null || dto.getLotGroupName() == null || dto.getLotGroupName().trim().isEmpty()) {
            throw new IllegalArgumentException("LotGroup 이름은 필수 입력 항목입니다.");
        }
        String lotGroupName = dto.getLotGroupName().trim();
        Optional<LotGroup> existing = lotGroupRepository.findByLotGroupName(lotGroupName);
        if (existing.isPresent()) {
            throw new IllegalArgumentException("이미 존재하는 LotGroup 이름입니다: " + lotGroupName);
        }

        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "LotGroupCreated";
        String eventUser = (dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto.getEventComment() != null)
                ? dto.getEventComment().trim() : "LotGroup created";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        LotGroupCreateCommand command = LotGroupCreateCommand.builder()
                .transactionInfo(tx)
                .lotGroupName(lotGroupName)
                .originalLotGroupName(dto.getOriginalLotGroupName())
                .lotGroupStatus(dto.getLotGroupStatus())
                .itemId(dto.getItemId())
                .totalQuantity(dto.getTotalQuantity())
                .holdState(dto.getHoldState())
                .reasonCode(dto.getReasonCode())
                .build();

        LotGroup saved = lotGroupRepository.save(LotGroup.create(command));
        LotGroupHistoryEntity historyEntity = lotGroupMapper.toHistoryEntity(saved);
        historyService.saveHistory(historyEntity);
        return saved;
    }

    @Transactional(value = "mssqlTransactionManager")
    public LotGroup updateLotGroup(Long id, LotGroupUpdateRequestDto dto) {
        if (id == null || dto == null) {
            throw new IllegalArgumentException("수정할 LotGroup ID 또는 정보가 유효하지 않습니다.");
        }
        Optional<LotGroup> optional = lotGroupRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("수정할 대상 LotGroup이 존재하지 않습니다. ID: " + id);
        }

        LotGroup lotGroup = optional.get();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "LotGroupModified";
        String eventUser = (dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto.getEventComment() != null)
                ? dto.getEventComment().trim() : "LotGroup modified";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        LotGroupUpdateCommand command = LotGroupUpdateCommand.builder()
                .transactionInfo(tx)
                .lotGroupName(dto.getLotGroupName())
                .originalLotGroupName(dto.getOriginalLotGroupName())
                .lotGroupStatus(dto.getLotGroupStatus())
                .itemId(dto.getItemId())
                .totalQuantity(dto.getTotalQuantity())
                .holdState(dto.getHoldState())
                .reasonCode(dto.getReasonCode())
                .build();

        lotGroup.update(command);
        LotGroup updated = lotGroupRepository.save(lotGroup);
        LotGroupHistoryEntity historyEntity = lotGroupMapper.toHistoryEntity(updated);
        historyService.saveHistory(historyEntity);
        return updated;
    }

    @Transactional(value = "mssqlTransactionManager")
    public void deleteLotGroup(Long id, String eventUser, String eventComment) {
        if (id == null) {
            return;
        }
        Optional<LotGroup> optional = lotGroupRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("삭제할 대상 LotGroup이 존재하지 않습니다. ID: " + id);
        }

        LotGroup lotGroup = optional.get();
        String user = (eventUser != null && !eventUser.trim().isEmpty()) ? eventUser.trim() : "SYSTEM";
        String comment = (eventComment != null && !eventComment.trim().isEmpty()) ? eventComment.trim() : "LotGroup deleted";
        TransactionInfo tx = TransactionInfo.now("LotGroupDeleted", user, comment);

        lotGroup.delete(tx);
        LotGroupHistoryEntity historyEntity = lotGroupMapper.toHistoryEntity(lotGroup);
        historyService.saveHistory(historyEntity);

        lotGroupRepository.deleteById(id);
    }

}