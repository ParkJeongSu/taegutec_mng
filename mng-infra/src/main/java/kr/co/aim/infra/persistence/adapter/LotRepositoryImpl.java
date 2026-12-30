package kr.co.aim.infra.persistence.adapter;

import com.querydsl.core.Tuple;
import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.PathBuilder;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import kr.co.aim.domain.model.Carrier;
import kr.co.aim.domain.repository.condition.LotHistorySearchCondition;
import kr.co.aim.domain.repository.condition.LotSearchCondition;
import kr.co.aim.domain.repository.dto.powder.LotResponse;
import kr.co.aim.domain.model.Lot;
import kr.co.aim.domain.model.LotHistory;
import kr.co.aim.domain.repository.LotRepository;
import kr.co.aim.infra.persistence.entity.CarrierEntity;
import kr.co.aim.infra.persistence.entity.LotEntity;
import kr.co.aim.infra.persistence.entity.LotHistoryEntity;
import kr.co.aim.infra.persistence.mapper.CarrierMapper;
import kr.co.aim.infra.persistence.mapper.LotMapper;
import kr.co.aim.infra.persistence.springdatajpa.LotJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static kr.co.aim.infra.persistence.entity.QCarrierEntity.carrierEntity;
import static kr.co.aim.infra.persistence.entity.QLotEntity.lotEntity;
import static kr.co.aim.infra.persistence.entity.QLotHistoryEntity.lotHistoryEntity;

@Repository
@RequiredArgsConstructor
public class LotRepositoryImpl implements LotRepository {

    private final LotJpaRepository jpaRepository;
    private final LotMapper mapper;
    private final CarrierMapper carrierMapper;
    private final JPAQueryFactory queryFactory;

    @Override
    public List<Lot> findAll() {
        return jpaRepository.findAll().stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<Lot> findById(Long id) {
        return jpaRepository.findById(id)
                .map(mapper::toDomain);
    }

    @Override
    public Optional<LotResponse> findLotResponseById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        Tuple tuple = queryFactory
                .select(lotEntity, carrierEntity)
                .from(lotEntity)
                .leftJoin(carrierEntity)
                .on(lotEntity.carrierName.eq(carrierEntity.carrierName))
                .where(lotEntity.id.eq(id))
                .fetchOne();

        if (tuple == null) {
            return Optional.empty();
        }
        LotEntity lot = tuple.get(lotEntity);
        if (lot == null) {
            return Optional.empty();
        }
        CarrierEntity carrier = tuple.get(carrierEntity);
        Lot lotDomain = mapper.toDomain(lot);
        Carrier carrierDomain = (carrier != null) ? carrierMapper.toDomain(carrier) : null;
        return Optional.ofNullable(LotResponse.fromLotAndCarrier(lotDomain, carrierDomain));
    }

    @Override
    public Optional<Lot> findByLotName(String lotName) {
        return jpaRepository.findByLotName(lotName).map(mapper::toDomain);
    }

    @Override
    public List<Lot> findByLotNameAndProductionStatusNot(String lotName, String productionStatus) {
        return jpaRepository.findByLotNameAndProductionStatusNot(lotName,productionStatus).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<Lot> findByLotNameAndCarrierName(String lotName, String carrierName) {
        return jpaRepository.findByLotNameAndCarrierName(lotName,carrierName).map(mapper::toDomain);
    }

    @Override
    public Optional<Lot> findByCarrierName(String carrierName) {
        return jpaRepository.findByCarrierName(carrierName).map(mapper::toDomain);

    }

    @Override
    public List<Lot> findByLotGroupName(String lotGroupName) {
        return jpaRepository.findByLotGroupName(lotGroupName).stream().map(mapper::toDomain).collect(Collectors.toList());
    }

    @Override
    public List<Lot> findAllByCarrierName(String carrierName) {
        return jpaRepository.findAllByCarrierName(carrierName).stream().map(mapper::toDomain).collect(Collectors.toList());
    }

    @Override
    public List<Lot> findByOrderIdAndOrderLineNumber(String orderId, String orderLineNumber) {
        return jpaRepository.findByOrderIdAndOrderLineNumber(orderId, orderLineNumber).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Lot> findByMngKey(Long mngKey) {
        return jpaRepository.findByMngKey(mngKey).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Lot save(Lot mapping) {
        LotEntity entity = mapper.toEntity(mapping);
        LotEntity savedEntity = jpaRepository.save(entity);
        return mapper.toDomain(savedEntity);
    }

    @Override
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }

    @Override
    public void deleteAllByIdInBatch(List<Long> ids) {
        jpaRepository.deleteAllByIdInBatch(ids);
    }

    @Override
    public List<LotHistory> findHistoryByPeriod(LocalDateTime start, LocalDateTime end) {
        List<LotHistoryEntity> entities = queryFactory
                .selectFrom(lotHistoryEntity)
                .where(lotHistoryEntity.eventTime.between(start, end))
                .orderBy(lotHistoryEntity.lotName.asc(), lotHistoryEntity.eventTime.asc())
                .fetch();

        List<LotHistory> domains = new ArrayList<>();
        for (LotHistoryEntity entity : entities) {
            domains.add(mapper.toDomain(entity));
        }
        return domains;
    }

    @Override
    public List<Lot> findByMantiRequestStateAndMantiRequestTimeBeforeAndMantiReplyTimeIsNull(String mantiRequestState, LocalDateTime thresholdTime) {
        List<LotEntity> entities = jpaRepository
                .findByMantiRequestStateAndMantiRequestTimeBeforeAndMantiReplyTimeIsNull(mantiRequestState, thresholdTime);

        List<Lot> domains = new ArrayList<>();
        for (LotEntity entity : entities) {
            domains.add(mapper.toDomain(entity));
        }
        return domains;
    }

    @Override
    public Page<LotResponse> findLotWithConditions(LotSearchCondition condition, Pageable pageable) {
        JPAQuery<Tuple> query = queryFactory
                .select(lotEntity, carrierEntity)
                .from(lotEntity)
                .leftJoin(carrierEntity)
                .on(lotEntity.carrierName.eq(carrierEntity.carrierName))
                .where(createSearchPredicates(condition));

        query.orderBy(getOrderSpecifiers(pageable.getSort()));

        if (pageable.isPaged()) {
            query.offset(pageable.getOffset());
            query.limit(pageable.getPageSize());
        }

        List<Tuple> content = query.fetch();
        List<LotResponse> converted = new ArrayList<>();
        for (Tuple tuple : content) {
            LotEntity lot = tuple.get(lotEntity);
            CarrierEntity carrier = tuple.get(carrierEntity);

            Lot lotDomain = mapper.toDomain(lot);
            Carrier carrierDomain = (carrier != null) ? carrierMapper.toDomain(carrier) : null;
            LotResponse response = LotResponse.fromLotAndCarrier(lotDomain, carrierDomain);
            if (response != null) {
                converted.add(response);
            }
        }

        long total;
        if (pageable.isPaged()) {
            Long count = queryFactory
                    .select(lotEntity.count())
                    .from(lotEntity)
                    .where(createSearchPredicates(condition))
                    .fetchOne();

            total = (count != null) ? count : 0L;
        } else {
            total = converted.size();
        }

        return new PageImpl<>(converted, pageable, total);
    }

    @Override
    public Page<Carrier> findDistinctCarriersByLotConditions(LotSearchCondition condition, Pageable pageable) {
        JPAQuery<CarrierEntity> query = queryFactory
                .selectDistinct(carrierEntity)
                .from(lotEntity)
                .join(carrierEntity)
                .on(lotEntity.carrierName.eq(carrierEntity.carrierName))
                .where(createSearchPredicates(condition));

        query.orderBy(getCarrierOrderSpecifiers(pageable.getSort()));

        if (pageable.isPaged()) {
            query.offset(pageable.getOffset());
            query.limit(pageable.getPageSize());
        }

        List<CarrierEntity> content = query.fetch();
        List<Carrier> converted = new ArrayList<>();
        for (CarrierEntity entity : content) {
            if (entity != null) {
                converted.add(carrierMapper.toDomain(entity));
            }
        }

        long total;
        if (pageable.isPaged()) {
            Long count = queryFactory
                    .select(carrierEntity.id.countDistinct())
                    .from(lotEntity)
                    .join(carrierEntity)
                    .on(lotEntity.carrierName.eq(carrierEntity.carrierName))
                    .where(createSearchPredicates(condition))
                    .fetchOne();

            total = (count != null) ? count : 0L;
        } else {
            total = converted.size();
        }

        return new PageImpl<>(converted, pageable, total);
    }

    private OrderSpecifier<?>[] getCarrierOrderSpecifiers(Sort sort) {
        List<OrderSpecifier> orders = new ArrayList<>();
        if (sort != null && sort.isSorted()) {
            for (Sort.Order order : sort) {
                Order direction = order.isAscending() ? Order.ASC : Order.DESC;
                PathBuilder pathBuilder = new PathBuilder<>(carrierEntity.getType(), carrierEntity.getMetadata());
                orders.add(new OrderSpecifier(direction, pathBuilder.get(order.getProperty())));
            }
        }
        if (orders.isEmpty()) {
            orders.add(new OrderSpecifier(Order.DESC, carrierEntity.id));
        }
        return orders.toArray(new OrderSpecifier[0]);
    }

    @Override
    public List<Lot> findByOrderIdAndOrderLineNumberAndProductionStatusIn(String orderId, String orderLineNumber, List<String> productionStatus) {
        return jpaRepository.findByOrderIdAndOrderLineNumberAndProductionStatusIn(orderId,orderLineNumber,productionStatus).stream().map(mapper::toDomain).collect(Collectors.toList());
    }

    @Override
    public List<Lot> findLotForUnpacking(String lotGroupName, String productionStatus, String carrierType) {
        return jpaRepository.findLotForUnpacking(lotGroupName,productionStatus,carrierType).stream().map(mapper::toDomain).collect(Collectors.toList());
    }

    private OrderSpecifier<?>[] getOrderSpecifiers(Sort sort) {
        List<OrderSpecifier> orders = new ArrayList<>();
        if (sort.isSorted()) {
            for (Sort.Order order : sort) {
                Order direction = order.isAscending() ? Order.ASC : Order.DESC;
                PathBuilder pathBuilder = new PathBuilder<>(lotEntity.getType(), lotEntity.getMetadata());
                orders.add(new OrderSpecifier(direction, pathBuilder.get(order.getProperty())));
            }
        }
        if (orders.isEmpty()) {
            orders.add(new OrderSpecifier(Order.DESC, lotEntity.id));
        }
        return orders.toArray(new OrderSpecifier[0]);
    }

    // == 동적 쿼리를 위한 BooleanExpression 메소드들 ==

    private BooleanExpression[] createSearchPredicates(LotSearchCondition condition) {
        if (condition == null) {
            return new BooleanExpression[0];
        }
        return new BooleanExpression[] {
                idEq(condition.getId()),
                lotNameContains(condition.getLotName()),
                carrierNameContains(condition.getCarrierName()),
                oldCarrierNameContains(condition.getOldCarrierName()),
                productDefNameContains(condition.getProductDefName()),
                lotGroupIdEq(condition.getLotGroupId()),
                lotGroupNameContains(condition.getLotGroupName()),
                orderIdContains(condition.getOrderId()),
                orderLineNumberContains(condition.getOrderLineNumber()),
                productionOrderIdEq(condition.getProductionOrderId()),
                seqEq(condition.getSeq()),
                lotStatusContains(condition.getLotStatus()),
                productionStatusContains(condition.getProductionStatus()),
                processStatusContains(condition.getProcessStatus()),
                quantityEq(condition.getQuantity()),
                galQuantityEq(condition.getGalQuantity()),
                mngKeyEq(condition.getMngKey()),
                createTimeEq(condition.getCreateTime()),
                dueDateEq(condition.getDueDate()),
                validationTimeEq(condition.getValidationTime()),
                jobStartTimeEq(condition.getJobStartTime()),
                jobEndTimeEq(condition.getJobEndTime()),
                mantiRequestStateContains(condition.getMantiRequestState()),
                mantiRequestTimeEq(condition.getMantiRequestTime()),
                mantiReplyTimeEq(condition.getMantiReplyTime()),
                rrnRequestStateContains(condition.getRrnRequestState()),
                rrnRequestTimeEq(condition.getRrnRequestTime()),
                rrnReplyTimeEq(condition.getRrnReplyTime()),
                nextEquipmentNameContains(condition.getNextEquipmentName()),
                holdStateContains(condition.getHoldState()),
                reasonCodeContains(condition.getReasonCode()),
                eventNameContains(condition.getEventName()),
                eventTimeEq(condition.getEventTime()),
                eventUserContains(condition.getEventUser()),
                eventCommentContains(condition.getEventComment())
        };
    }

    private BooleanExpression idEq(Long id) {
        return id != null ? lotEntity.id.eq(id) : null;
    }

    private BooleanExpression lotNameContains(String lotName) {
        return StringUtils.hasText(lotName) ? lotEntity.lotName.contains(lotName) : null;
    }

    private BooleanExpression carrierNameContains(String carrierName) {
        return StringUtils.hasText(carrierName) ? lotEntity.carrierName.contains(carrierName) : null;
    }

    private BooleanExpression oldCarrierNameContains(String oldCarrierName) {
        return StringUtils.hasText(oldCarrierName) ? lotEntity.oldCarrierName.contains(oldCarrierName) : null;
    }

    private BooleanExpression productDefNameContains(String productDefName) {
        return StringUtils.hasText(productDefName) ? lotEntity.productDefName.contains(productDefName) : null;
    }

    private BooleanExpression lotGroupIdEq(Long lotGroupId) {
        return lotGroupId != null ? lotEntity.lotGroupId.eq(lotGroupId) : null;
    }

    private BooleanExpression lotGroupNameContains(String lotGroupName) {
        return StringUtils.hasText(lotGroupName) ? lotEntity.lotGroupName.contains(lotGroupName) : null;
    }

    private BooleanExpression orderIdContains(String orderId) {
        return StringUtils.hasText(orderId) ? lotEntity.orderId.contains(orderId) : null;
    }

    private BooleanExpression orderLineNumberContains(String orderLineNumber) {
        return StringUtils.hasText(orderLineNumber) ? lotEntity.orderLineNumber.contains(orderLineNumber) : null;
    }

    private BooleanExpression productionOrderIdEq(Long productionOrderId) {
        return productionOrderId != null ? lotEntity.productionOrderId.eq(productionOrderId) : null;
    }

    private BooleanExpression seqEq(Integer seq) {
        return seq != null ? lotEntity.seq.eq(seq) : null;
    }

    private BooleanExpression lotStatusContains(String lotStatus) {
        return StringUtils.hasText(lotStatus) ? lotEntity.lotStatus.contains(lotStatus) : null;
    }

    private BooleanExpression productionStatusContains(String productionStatus) {
        return StringUtils.hasText(productionStatus) ? lotEntity.productionStatus.contains(productionStatus) : null;
    }

    private BooleanExpression processStatusContains(String processStatus) {
        return StringUtils.hasText(processStatus) ? lotEntity.processStatus.contains(processStatus) : null;
    }

    private BooleanExpression quantityEq(BigDecimal quantity) {
        return quantity != null ? lotEntity.quantity.eq(quantity) : null;
    }

    private BooleanExpression galQuantityEq(BigDecimal galQuantity) {
        return galQuantity != null ? lotEntity.galQuantity.eq(galQuantity) : null;
    }

    private BooleanExpression mngKeyEq(Long mngKey) {
        return mngKey != null ? lotEntity.mngKey.eq(mngKey) : null;
    }

    private BooleanExpression createTimeEq(LocalDateTime createTime) {
        return createTime != null ? lotEntity.createTime.eq(createTime) : null;
    }

    private BooleanExpression dueDateEq(String dueDate) {
        if (!StringUtils.hasText(dueDate)) {
            return null;
        }
        String trimmed = dueDate.trim();
        LocalDate targetDate;
        try {
            if (trimmed.length() == 10) {
                targetDate = LocalDate.parse(trimmed);
            } else {
                String normalized = trimmed.replace(" ", "T");
                targetDate = LocalDateTime.parse(normalized).toLocalDate();
            }
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("올바르지 않은 dueDate 형식입니다: " + dueDate);
        }

        LocalDateTime startOfDay = targetDate.atStartOfDay();
        LocalDateTime startOfNextDay = targetDate.plusDays(1).atStartOfDay();

        return lotEntity.dueDate.goe(startOfDay)
                .and(lotEntity.dueDate.lt(startOfNextDay));
    }

    private BooleanExpression validationTimeEq(LocalDateTime validationTime) {
        return validationTime != null ? lotEntity.validationTime.eq(validationTime) : null;
    }

    private BooleanExpression jobStartTimeEq(LocalDateTime jobStartTime) {
        return jobStartTime != null ? lotEntity.jobStartTime.eq(jobStartTime) : null;
    }

    private BooleanExpression jobEndTimeEq(LocalDateTime jobEndTime) {
        return jobEndTime != null ? lotEntity.jobEndTime.eq(jobEndTime) : null;
    }

    private BooleanExpression mantiRequestStateContains(String mantiRequestState) {
        return StringUtils.hasText(mantiRequestState) ? lotEntity.mantiRequestState.contains(mantiRequestState) : null;
    }

    private BooleanExpression mantiRequestTimeEq(LocalDateTime mantiRequestTime) {
        return mantiRequestTime != null ? lotEntity.mantiRequestTime.eq(mantiRequestTime) : null;
    }

    private BooleanExpression mantiReplyTimeEq(LocalDateTime mantiReplyTime) {
        return mantiReplyTime != null ? lotEntity.mantiReplyTime.eq(mantiReplyTime) : null;
    }

    private BooleanExpression rrnRequestStateContains(String rrnRequestState) {
        return StringUtils.hasText(rrnRequestState) ? lotEntity.rrnRequestState.contains(rrnRequestState) : null;
    }

    private BooleanExpression rrnRequestTimeEq(LocalDateTime rrnRequestTime) {
        return rrnRequestTime != null ? lotEntity.rrnRequestTime.eq(rrnRequestTime) : null;
    }

    private BooleanExpression rrnReplyTimeEq(LocalDateTime rrnReplyTime) {
        return rrnReplyTime != null ? lotEntity.rrnReplyTime.eq(rrnReplyTime) : null;
    }

    private BooleanExpression nextEquipmentNameContains(String nextEquipmentName) {
        return StringUtils.hasText(nextEquipmentName) ? lotEntity.nextEquipmentName.contains(nextEquipmentName) : null;
    }

    private BooleanExpression holdStateContains(String holdState) {
        return StringUtils.hasText(holdState) ? lotEntity.holdState.contains(holdState) : null;
    }

    private BooleanExpression reasonCodeContains(String reasonCode) {
        return StringUtils.hasText(reasonCode) ? lotEntity.reasonCode.contains(reasonCode) : null;
    }

    private BooleanExpression eventNameContains(String eventName) {
        return StringUtils.hasText(eventName) ? lotEntity.eventName.contains(eventName) : null;
    }

    private BooleanExpression eventTimeEq(LocalDateTime eventTime) {
        return eventTime != null ? lotEntity.eventTime.eq(eventTime) : null;
    }

    private BooleanExpression eventUserContains(String eventUser) {
        return StringUtils.hasText(eventUser) ? lotEntity.eventUser.contains(eventUser) : null;
    }

    private BooleanExpression eventCommentContains(String eventComment) {
        return StringUtils.hasText(eventComment) ? lotEntity.eventComment.contains(eventComment) : null;
    }





    @Override
    public List<Lot> findAllById(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new ArrayList<>();
        }
        List<LotEntity> entities = jpaRepository.findAllById(ids);
        List<Lot> result = new ArrayList<>();
        for (LotEntity entity : entities) {
            result.add(mapper.toDomain(entity));
        }
        return result;
    }

    @Override
    public Page<LotHistory> findLotHistoryWithConditions(LotHistorySearchCondition condition, Pageable pageable) {
        JPAQuery<LotHistoryEntity> query = queryFactory
                .selectFrom(lotHistoryEntity)
                .where(createHistorySearchPredicates(condition));

        query.orderBy(getHistoryOrderSpecifiers(pageable.getSort()));

        if (pageable.isPaged()) {
            query.offset(pageable.getOffset());
            query.limit(pageable.getPageSize());
        }

        List<LotHistoryEntity> content = query.fetch();
        List<LotHistory> converted = new ArrayList<>();
        for (LotHistoryEntity entity : content) {
            converted.add(mapper.toDomain(entity));
        }

        long total;
        if (pageable.isPaged()) {
            Long count = queryFactory
                    .select(lotHistoryEntity.count())
                    .from(lotHistoryEntity)
                    .where(createHistorySearchPredicates(condition))
                    .fetchOne();
            total = (count != null) ? count : 0L;
        } else {
            total = converted.size();
        }

        return new PageImpl<>(converted, pageable, total);
    }

    private OrderSpecifier<?>[] getHistoryOrderSpecifiers(Sort sort) {
        List<OrderSpecifier> orders = new ArrayList<>();
        if (sort != null && sort.isSorted()) {
            for (Sort.Order order : sort) {
                Order direction = order.isAscending() ? Order.ASC : Order.DESC;
                PathBuilder pathBuilder = new PathBuilder<>(lotHistoryEntity.getType(), lotHistoryEntity.getMetadata());
                orders.add(new OrderSpecifier(direction, pathBuilder.get(order.getProperty())));
            }
        }
        if (orders.isEmpty()) {
            orders.add(new OrderSpecifier(Order.DESC, lotHistoryEntity.id));
        }
        return orders.toArray(new OrderSpecifier[0]);
    }

    private BooleanExpression[] createHistorySearchPredicates(LotHistorySearchCondition condition) {
        if (condition == null) {
            return new BooleanExpression[0];
        }
        return new BooleanExpression[] {
                historyIdEq(condition.getId()),
                historyLotNameContains(condition.getLotName()),
                historyCarrierNameContains(condition.getCarrierName()),
                historyOldCarrierNameContains(condition.getOldCarrierName()),
                historyProductDefNameContains(condition.getProductDefName()),
                historyLotGroupIdEq(condition.getLotGroupId()),
                historyLotGroupNameContains(condition.getLotGroupName()),
                historyOrderIdContains(condition.getOrderId()),
                historyOrderLineNumberContains(condition.getOrderLineNumber()),
                historyProductionOrderIdEq(condition.getProductionOrderId()),
                historySeqEq(condition.getSeq()),
                historyLotStatusContains(condition.getLotStatus()),
                historyProductionStatusContains(condition.getProductionStatus()),
                historyProcessStatusContains(condition.getProcessStatus()),
                historyQuantityEq(condition.getQuantity()),
                historyGalQuantityEq(condition.getGalQuantity()),
                historyMngKeyEq(condition.getMngKey()),
                historyCreateTimeEq(condition.getCreateTime()),
                historyDueDateEq(condition.getDueDate()),
                historyValidationTimeEq(condition.getValidationTime()),
                historyJobStartTimeEq(condition.getJobStartTime()),
                historyJobEndTimeEq(condition.getJobEndTime()),
                historyMantiRequestStateContains(condition.getMantiRequestState()),
                historyMantiRequestTimeEq(condition.getMantiRequestTime()),
                historyMantiReplyTimeEq(condition.getMantiReplyTime()),
                historyRrnRequestStateContains(condition.getRrnRequestState()),
                historyRrnRequestTimeEq(condition.getRrnRequestTime()),
                historyRrnReplyTimeEq(condition.getRrnReplyTime()),
                historyNextEquipmentNameContains(condition.getNextEquipmentName()),
                historyHoldStateContains(condition.getHoldState()),
                historyReasonCodeContains(condition.getReasonCode()),
                historyEventNameContains(condition.getEventName()),
                historyEventTimeEq(condition.getEventTime()),
                historyEventTimeBetween(condition.getFromEventTime(), condition.getToEventTime()),
                historyEventUserContains(condition.getEventUser()),
                historyEventCommentContains(condition.getEventComment())
        };
    }

    private BooleanExpression historyIdEq(Long id) {
        return id != null ? lotHistoryEntity.id.eq(id) : null;
    }

    private BooleanExpression historyLotNameContains(String lotName) {
        return StringUtils.hasText(lotName) ? lotHistoryEntity.lotName.contains(lotName) : null;
    }

    private BooleanExpression historyCarrierNameContains(String carrierName) {
        return StringUtils.hasText(carrierName) ? lotHistoryEntity.carrierName.contains(carrierName) : null;
    }

    private BooleanExpression historyOldCarrierNameContains(String oldCarrierName) {
        return StringUtils.hasText(oldCarrierName) ? lotHistoryEntity.oldCarrierName.contains(oldCarrierName) : null;
    }

    private BooleanExpression historyProductDefNameContains(String productDefName) {
        return StringUtils.hasText(productDefName) ? lotHistoryEntity.productDefName.contains(productDefName) : null;
    }

    private BooleanExpression historyLotGroupIdEq(Long lotGroupId) {
        return lotGroupId != null ? lotHistoryEntity.lotGroupId.eq(lotGroupId) : null;
    }

    private BooleanExpression historyLotGroupNameContains(String lotGroupName) {
        return StringUtils.hasText(lotGroupName) ? lotHistoryEntity.lotGroupName.contains(lotGroupName) : null;
    }

    private BooleanExpression historyOrderIdContains(String orderId) {
        return StringUtils.hasText(orderId) ? lotHistoryEntity.orderId.contains(orderId) : null;
    }

    private BooleanExpression historyOrderLineNumberContains(String orderLineNumber) {
        return StringUtils.hasText(orderLineNumber) ? lotHistoryEntity.orderLineNumber.contains(orderLineNumber) : null;
    }

    private BooleanExpression historyProductionOrderIdEq(Long productionOrderId) {
        return productionOrderId != null ? lotHistoryEntity.productionOrderId.eq(productionOrderId) : null;
    }

    private BooleanExpression historySeqEq(Integer seq) {
        return seq != null ? lotHistoryEntity.seq.eq(seq) : null;
    }

    private BooleanExpression historyLotStatusContains(String lotStatus) {
        return StringUtils.hasText(lotStatus) ? lotHistoryEntity.lotStatus.contains(lotStatus) : null;
    }

    private BooleanExpression historyProductionStatusContains(String productionStatus) {
        return StringUtils.hasText(productionStatus) ? lotHistoryEntity.productionStatus.contains(productionStatus) : null;
    }

    private BooleanExpression historyProcessStatusContains(String processStatus) {
        return StringUtils.hasText(processStatus) ? lotHistoryEntity.processStatus.contains(processStatus) : null;
    }

    private BooleanExpression historyQuantityEq(BigDecimal quantity) {
        return quantity != null ? lotHistoryEntity.quantity.eq(quantity) : null;
    }

    private BooleanExpression historyGalQuantityEq(BigDecimal galQuantity) {
        return galQuantity != null ? lotHistoryEntity.galQuantity.eq(galQuantity) : null;
    }

    private BooleanExpression historyMngKeyEq(Long mngKey) {
        return mngKey != null ? lotHistoryEntity.mngKey.eq(mngKey) : null;
    }

    private BooleanExpression historyCreateTimeEq(LocalDateTime createTime) {
        return createTime != null ? lotHistoryEntity.createTime.eq(createTime) : null;
    }

    private BooleanExpression historyDueDateEq(LocalDateTime dueDate) {
        return dueDate != null ? lotHistoryEntity.dueDate.eq(dueDate) : null;
    }

    private BooleanExpression historyValidationTimeEq(LocalDateTime validationTime) {
        return validationTime != null ? lotHistoryEntity.validationTime.eq(validationTime) : null;
    }

    private BooleanExpression historyJobStartTimeEq(LocalDateTime jobStartTime) {
        return jobStartTime != null ? lotHistoryEntity.jobStartTime.eq(jobStartTime) : null;
    }

    private BooleanExpression historyJobEndTimeEq(LocalDateTime jobEndTime) {
        return jobEndTime != null ? lotHistoryEntity.jobEndTime.eq(jobEndTime) : null;
    }

    private BooleanExpression historyMantiRequestStateContains(String mantiRequestState) {
        return StringUtils.hasText(mantiRequestState) ? lotHistoryEntity.mantiRequestState.contains(mantiRequestState) : null;
    }

    private BooleanExpression historyMantiRequestTimeEq(LocalDateTime mantiRequestTime) {
        return mantiRequestTime != null ? lotHistoryEntity.mantiRequestTime.eq(mantiRequestTime) : null;
    }

    private BooleanExpression historyMantiReplyTimeEq(LocalDateTime mantiReplyTime) {
        return mantiReplyTime != null ? lotHistoryEntity.mantiReplyTime.eq(mantiReplyTime) : null;
    }

    private BooleanExpression historyRrnRequestStateContains(String rrnRequestState) {
        return StringUtils.hasText(rrnRequestState) ? lotHistoryEntity.rrnRequestState.contains(rrnRequestState) : null;
    }

    private BooleanExpression historyRrnRequestTimeEq(LocalDateTime rrnRequestTime) {
        return rrnRequestTime != null ? lotHistoryEntity.rrnRequestTime.eq(rrnRequestTime) : null;
    }

    private BooleanExpression historyRrnReplyTimeEq(LocalDateTime rrnReplyTime) {
        return rrnReplyTime != null ? lotHistoryEntity.rrnReplyTime.eq(rrnReplyTime) : null;
    }

    private BooleanExpression historyNextEquipmentNameContains(String nextEquipmentName) {
        return StringUtils.hasText(nextEquipmentName) ? lotHistoryEntity.nextEquipmentName.contains(nextEquipmentName) : null;
    }

    private BooleanExpression historyHoldStateContains(String holdState) {
        return StringUtils.hasText(holdState) ? lotHistoryEntity.holdState.contains(holdState) : null;
    }

    private BooleanExpression historyReasonCodeContains(String reasonCode) {
        return StringUtils.hasText(reasonCode) ? lotHistoryEntity.reasonCode.contains(reasonCode) : null;
    }

    private BooleanExpression historyEventNameContains(String eventName) {
        return StringUtils.hasText(eventName) ? lotHistoryEntity.eventName.contains(eventName) : null;
    }

    private BooleanExpression historyEventTimeEq(LocalDateTime eventTime) {
        return eventTime != null ? lotHistoryEntity.eventTime.eq(eventTime) : null;
    }

    private BooleanExpression historyEventTimeBetween(LocalDateTime fromEventTime, LocalDateTime toEventTime) {
        if (fromEventTime != null && toEventTime != null) {
            return lotHistoryEntity.eventTime.between(fromEventTime, toEventTime);
        }
        if (fromEventTime != null) {
            return lotHistoryEntity.eventTime.goe(fromEventTime);
        }
        if (toEventTime != null) {
            return lotHistoryEntity.eventTime.loe(toEventTime);
        }
        return null;
    }

    private BooleanExpression historyEventUserContains(String eventUser) {
        return StringUtils.hasText(eventUser) ? lotHistoryEntity.eventUser.contains(eventUser) : null;
    }

    private BooleanExpression historyEventCommentContains(String eventComment) {
        return StringUtils.hasText(eventComment) ? lotHistoryEntity.eventComment.contains(eventComment) : null;
    }
}