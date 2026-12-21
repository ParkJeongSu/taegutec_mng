package kr.co.aim.infra.persistence.adapter;

import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.PathBuilder;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import kr.co.aim.domain.model.Port;
import kr.co.aim.domain.repository.PortRepository;
import kr.co.aim.domain.repository.condition.PortSearchCondition;
import kr.co.aim.infra.persistence.entity.PortEntity;
import kr.co.aim.infra.persistence.mapper.PortMapper;
import kr.co.aim.infra.persistence.springdatajpa.PortJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static kr.co.aim.infra.persistence.entity.QPortEntity.portEntity;

/**
 * UserRepository의 JPA 기반 구현체.
 * 실제 DB 작업은 Spring Data JPA가 제공하는 JpaRepository에 위임합니다.
 */

@Repository
@RequiredArgsConstructor
public class PortRepositoryImpl implements PortRepository {
    // Spring Data JPA가 자동으로 구현해주는 JPA 리포지토리. UserEntity를 다룬다.
    private final PortJpaRepository portJpaRepository;
    private final PortMapper portMapper;
    private final JPAQueryFactory queryFactory; // ✨ JPAQueryFactory 주입


    @Override
    public Port save(Port port) {
        // 1. Domain -> Entity 변환
        PortEntity entity = portMapper.toEntity(port);
        // 2. JPA 리포지토리를 통해 DB에 저장
        PortEntity savedEntity = portJpaRepository.save(entity);
        // 3. 저장된 Entity -> Domain 변환 후 반환
        return portMapper.toDomain(savedEntity);
    }

    @Override
    public List<Port> findAll() {
        return portJpaRepository.findAll().stream().map(portMapper::toDomain).collect(Collectors.toList());
    }

    @Override
    public Optional<Port> findById(Long id) {
        return portJpaRepository.findById(id).map(portMapper::toDomain);
    }

    @Override
    public Optional<Port> findByEquipmentNameAndPortName(String equipmentName, String portName) {
        return portJpaRepository.findByEquipmentNameAndPortName(equipmentName,portName).map(portMapper::toDomain);
    }

    @Override
    public Optional<Port> findWithLockByEquipmentNameAndPortName(String equipmentName, String portName) {
        return portJpaRepository.findWithLockByEquipmentNameAndPortName(equipmentName,portName).map(portMapper::toDomain);
    }

    @Override
    public List<Port> findByTransportState(String transportState) {
        return portJpaRepository.findByTransportState(transportState).stream().map(portMapper::toDomain).collect(Collectors.toList());
    }

    @Override
    public List<Port> findByEquipmentNameAndPortType(String equipmentName, String portType) {
        return portJpaRepository.findByEquipmentNameAndPortType(equipmentName,portType).stream().map(portMapper::toDomain).collect(Collectors.toList());
    }

    @Override
    public List<Port> findPortsWithEarliestTransportOrder(String transportState, String transportType, String transportStatus) {
        return portJpaRepository.findPortsWithEarliestTransportOrder(transportState,transportType,transportStatus).stream().map(portMapper::toDomain).collect(Collectors.toList());
    }

    @Override
    public List<Port> findEarliestPortPerWorkCenter(String transportState,List<String> detailPortType) {
        return portJpaRepository.findEarliestPortPerWorkCenter(transportState,detailPortType).stream().map(portMapper::toDomain).collect(Collectors.toList());
    }

    @Override
    public void deleteAllByIdInBatch(List<Long> ids) {
        portJpaRepository.deleteAllByIdInBatch(ids);
    }

    @Override
    public List<Port> findByTransportStateAndPortRoleType(String transportState, String portRoleType) {
        return portJpaRepository.findByTransportStateAndPortRoleType(transportState,portRoleType).stream().map(portMapper::toDomain).collect(Collectors.toList());
    }

    @Override
    public List<Port> findByTransportStateAndDetailPortTypeIn(String transportState, List<String> detailPortType) {
        return portJpaRepository.findByTransportStateAndDetailPortTypeIn(transportState,detailPortType).stream().map(portMapper::toDomain).collect(Collectors.toList());
    }

    @Override
    public Page<Port> findPortWithConditions(PortSearchCondition condition, Pageable pageable) {
        JPAQuery<PortEntity> query = queryFactory
                .selectFrom(portEntity)
                .where(createSearchPredicates(condition));

        query.orderBy(getOrderSpecifiers(pageable.getSort()));

        if (pageable.isPaged()) {
            query.offset(pageable.getOffset());
            query.limit(pageable.getPageSize());
        }

        List<PortEntity> content = query.fetch();
        List<Port> converted = new ArrayList<>();
        for (PortEntity entity : content) {
            converted.add(portMapper.toDomain(entity));
        }

        long total;
        if (pageable.isPaged()) {
            Long count = queryFactory
                    .select(portEntity.count())
                    .from(portEntity)
                    .where(createSearchPredicates(condition))
                    .fetchOne();
            total = (count != null) ? count : 0L;
        } else {
            total = converted.size();
        }

        return new PageImpl<>(converted, pageable, total);
    }

    @Override
    public List<Port> findAllById(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new ArrayList<>();
        }
        List<PortEntity> entities = portJpaRepository.findAllById(ids);
        List<Port> result = new ArrayList<>();
        for (PortEntity entity : entities) {
            result.add(portMapper.toDomain(entity));
        }
        return result;
    }

    @Override
    public void deleteById(Long id) {
        portJpaRepository.deleteById(id);
    }

    private OrderSpecifier<?>[] getOrderSpecifiers(Sort sort) {
        List<OrderSpecifier> orders = new ArrayList<>();
        if (sort != null && sort.isSorted()) {
            for (Sort.Order order : sort) {
                Order direction = order.isAscending() ? Order.ASC : Order.DESC;
                PathBuilder pathBuilder = new PathBuilder<>(portEntity.getType(), portEntity.getMetadata());
                orders.add(new OrderSpecifier(direction, pathBuilder.get(order.getProperty())));
            }
        }
        if (orders.isEmpty()) {
            orders.add(new OrderSpecifier(Order.DESC, portEntity.id));
        }
        return orders.toArray(new OrderSpecifier[0]);
    }

    private BooleanExpression[] createSearchPredicates(PortSearchCondition condition) {
        if (condition == null) {
            return new BooleanExpression[0];
        }
        return new BooleanExpression[] {
                idEq(condition.getId()),
                equipmentNameContains(condition.getEquipmentName()),
                portNameContains(condition.getPortName()),
                portTypeContains(condition.getPortType()),
                descriptionContains(condition.getDescription()),
                connectedStockerContains(condition.getConnectedStocker()),
                transportModeContains(condition.getTransportMode()),
                portStateContains(condition.getPortState()),
                resourceStateContains(condition.getResourceState()),
                transportStateContains(condition.getTransportState()),
                carrierNameContains(condition.getCarrierName()),
                transportJobIdEq(condition.getTransportJobId()),
                eventNameContains(condition.getEventName()),
                eventTimeEq(condition.getEventTime()),
                eventUserContains(condition.getEventUser()),
                eventCommentContains(condition.getEventComment())
        };
    }

    private BooleanExpression idEq(Long id) {
        return id != null ? portEntity.id.eq(id) : null;
    }

    private BooleanExpression equipmentNameContains(String equipmentName) {
        return StringUtils.hasText(equipmentName) ? portEntity.equipmentName.contains(equipmentName) : null;
    }

    private BooleanExpression portNameContains(String portName) {
        return StringUtils.hasText(portName) ? portEntity.portName.contains(portName) : null;
    }

    private BooleanExpression portTypeContains(String portType) {
        return StringUtils.hasText(portType) ? portEntity.portType.contains(portType) : null;
    }

    private BooleanExpression descriptionContains(String description) {
        return StringUtils.hasText(description) ? portEntity.description.contains(description) : null;
    }

    private BooleanExpression connectedStockerContains(String connectedStocker) {
        return StringUtils.hasText(connectedStocker) ? portEntity.connectedStocker.contains(connectedStocker) : null;
    }

    private BooleanExpression transportModeContains(String transportMode) {
        return StringUtils.hasText(transportMode) ? portEntity.transportMode.contains(transportMode) : null;
    }

    private BooleanExpression portStateContains(String portState) {
        return StringUtils.hasText(portState) ? portEntity.portState.contains(portState) : null;
    }

    private BooleanExpression resourceStateContains(String resourceState) {
        return StringUtils.hasText(resourceState) ? portEntity.resourceState.contains(resourceState) : null;
    }

    private BooleanExpression transportStateContains(String transportState) {
        return StringUtils.hasText(transportState) ? portEntity.transportState.contains(transportState) : null;
    }

    private BooleanExpression carrierNameContains(String carrierName) {
        return StringUtils.hasText(carrierName) ? portEntity.carrierName.contains(carrierName) : null;
    }

    private BooleanExpression transportJobIdEq(Long transportJobId) {
        return transportJobId != null ? portEntity.transportJobId.eq(transportJobId) : null;
    }

    private BooleanExpression eventNameContains(String eventName) {
        return StringUtils.hasText(eventName) ? portEntity.eventName.contains(eventName) : null;
    }

    private BooleanExpression eventTimeEq(LocalDateTime eventTime) {
        return eventTime != null ? portEntity.eventTime.eq(eventTime) : null;
    }

    private BooleanExpression eventUserContains(String eventUser) {
        return StringUtils.hasText(eventUser) ? portEntity.eventUser.contains(eventUser) : null;
    }

    private BooleanExpression eventCommentContains(String eventComment) {
        return StringUtils.hasText(eventComment) ? portEntity.eventComment.contains(eventComment) : null;
    }

}
