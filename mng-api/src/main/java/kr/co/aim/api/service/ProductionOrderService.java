package kr.co.aim.api.service;

import kr.co.aim.api.dto.ProductionOrderContainerAssignRequestDto;
import kr.co.aim.api.dto.ProductionOrderContainerDeassignRequestDto;
import kr.co.aim.api.dto.ProductionOrderContainerEndRequestDto;
import kr.co.aim.api.dto.ProductionOrderContainerSeqModifyRequestDto;
import kr.co.aim.api.dto.ProductionOrderContainerStartRequestDto;
import kr.co.aim.api.dto.ProductionOrderCreateRequestDto;
import kr.co.aim.api.dto.ProductionOrderHoldRequestDto;
import kr.co.aim.api.dto.ProductionOrderLotAssignRequestDto;
import kr.co.aim.api.dto.ProductionOrderLotDeassignRequestDto;
import kr.co.aim.api.dto.ProductionOrderLotEndRequestDto;
import kr.co.aim.api.dto.ProductionOrderLotStartRequestDto;
import kr.co.aim.api.dto.ProductionOrderReleaseRequestDto;
import kr.co.aim.api.dto.ProductionOrderUpdateRequestDto;
import kr.co.aim.api.vo.powder.sim.H2TransReportVo;
import kr.co.aim.api.vo.powder.sim.ProductionOrderContext;
import kr.co.aim.common.format.LotName;
import kr.co.aim.common.format.ProcessJobEndedBody;
import kr.co.aim.common.format.ProcessJobStartedBody;
import kr.co.aim.common.format.request.BaseMessage;
import kr.co.aim.domain.command.*;
import kr.co.aim.domain.repository.CarrierRepository;
import kr.co.aim.domain.repository.LotRepository;
import kr.co.aim.domain.repository.dto.ProductionOrderDeleteRequestDto;
import kr.co.aim.domain.repository.dto.powder.DailyProductionSummaryResponse;
import kr.co.aim.domain.repository.dto.powder.DueDateOrderSummaryResponse;
import kr.co.aim.domain.repository.dto.powder.EquipmentProductionCountResponse;
import kr.co.aim.domain.repository.dto.powder.ProductionOrderResponse;
import kr.co.aim.common.enums.*;
import kr.co.aim.common.record.TransactionInfo;
import kr.co.aim.domain.model.*;
import kr.co.aim.domain.repository.ProductionOrderRepository;
import kr.co.aim.domain.repository.ZoneMappingRepository;
import kr.co.aim.domain.repository.condition.ProductionOrderHistorySearchCondition;
import kr.co.aim.domain.repository.condition.ProductionOrderSearchCondition;
import kr.co.aim.domain.repository.condition.ProductionOrderSummarySearchCondition;
import kr.co.aim.infra.persistence.db2entity.powder.H2OrderDPEntity;
import kr.co.aim.infra.persistence.db2entity.powder.H2OrderMPEntity;
import kr.co.aim.infra.persistence.db2entity.powder.IdocPEntity;
import kr.co.aim.infra.persistence.entity.LotHistoryEntity;
import kr.co.aim.infra.persistence.entity.ProductionOrderHistoryEntity;
import kr.co.aim.infra.persistence.mapper.CarrierMapper;
import kr.co.aim.infra.persistence.mapper.LotMapper;
import kr.co.aim.infra.persistence.mapper.ProductionOrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductionOrderService {
    private final ProductionOrderRepository productionOrderRepository;
    private final ProductionOrderMapper productionOrderMapper;
    private final LotRepository lotRepository;
    private final LotMapper lotMapper;
    private final CarrierRepository carrierRepository;
    private final CarrierMapper carrierMapper;
    private final HistoryService historyService;
    private final ZoneMappingRepository zoneMappingRepository;
    private final ProcessJobService processJobService;

    public ProductionOrder createBaseBuilder(ProductionOrderContext context) {
        TransactionInfo transactionInfo = TransactionInfo.now(
                EventName.TRANSFER.getValue(),
                SystemName.MNG.getValue(),
                "");
        String productionOrderType = "";
        if(context.getIdoc().getIdocTypId() == 12L){
            productionOrderType = ProductionOrderType.MATERIAL_INBOUND.getValue();
        }else if(context.getIdoc().getIdocTypId() == 13L){
            productionOrderType = ProductionOrderType.UNPACKING.getValue();
        }
        IdocPEntity idoc = context.getIdoc();
        H2OrderMPEntity master = context.getMaster();
        H2OrderDPEntity detail = context.getDetail();

        String orderLineNumber = ObjectUtils.isNotEmpty(detail.getRrn()) ? detail.getRrn().toString() : "";
        String lotName = detail.getLot()== null ? "" : detail.getLot().toString();

        ProductionOrderCreateCommand command =
                ProductionOrderCreateCommand
                        .builder()
                        .transactionInfo(transactionInfo)
                        //.id()
                        .orderId(detail.getCOrderId())
                        .orderLineNumber(orderLineNumber)
                        .lotName(lotName)
                        //.description()
                        .itemName(detail.getCPartId())
                        //.recipeName()
                        //.carrierName()
                        .idocId(detail.getIdocId())
                        .h2OrderDpLineId(detail.getLineId())
                        .galKey(detail.getGalKey())
                        .productionOrderType(productionOrderType)
                        .productionOrderState(ProductionOrderState.CREATED.getValue())
                        .holdState(HoldState.NOT_ON_HOLD.getValue())
                        //.reasonCode()
                        .equipmentName(detail.getMachine())
                        .planQuantity(detail.getQty())
                        //.releasedQuantity()
                        //.startedQuantity()
                        //.endedQuantity()
                        //.scrappedQuantity()
                        .createTime(transactionInfo.eventTime())
                        //.releaseTime()
                        //.completeTime()
                        //.validationTime()
                        .createUser(SystemName.MNG.getValue())
                        //.releaseUser()
                        //.completeUser()
                        //.dueDate()
                        .eventName(transactionInfo.eventName())
                        .eventTime(transactionInfo.eventTime())
                        .eventUser(transactionInfo.eventUser())
                        .eventComment(transactionInfo.eventComment())
                        .build();

        return ProductionOrder.create(command);
    }

    @Transactional(value = "mssqlTransactionManager",propagation = Propagation.REQUIRES_NEW)
    public ProductionOrder createProductionOrder(ProductionOrder productionOrder) {
        ProductionOrder savedProductionOrder = productionOrderRepository.save(productionOrder);
        ProductionOrderHistoryEntity historyEntity = productionOrderMapper.toHistoryEntity(savedProductionOrder);
        historyService.saveHistory(historyEntity);
        return savedProductionOrder;
    }

    @Transactional(value = "mssqlTransactionManager")
    public Optional<ProductionOrder> updateOrderState(TransactionInfo tx ,Long productionOrderId, String orderState){
        Optional<ProductionOrder> optionalProductionOrder = productionOrderRepository.findById(productionOrderId);
        if(optionalProductionOrder.isPresent()){
            ProductionOrder productionOrder = optionalProductionOrder.get();
            ProductionOrderUpdateStateCommand command =
                    ProductionOrderUpdateStateCommand
                            .builder()
                            .transactionInfo(tx)
                            .productionOrderState(orderState)
                            .build();
            productionOrder.updateState(command);
            productionOrder = productionOrderRepository.save(productionOrder);
            ProductionOrderHistoryEntity historyEntity = productionOrderMapper.toHistoryEntity(productionOrder);
            historyService.saveHistory(historyEntity);
            return Optional.of(productionOrder);
        }
        return Optional.empty();
    }

    @Transactional(value = "mssqlTransactionManager")
    public ProductionOrder registerProductionOrder(ProductionOrderContext context) {
        ProductionOrder productionOrder = createBaseBuilder(context);
        ProductionOrder savedProductionOrder = productionOrderRepository.save(productionOrder);
        ProductionOrderHistoryEntity historyEntity = productionOrderMapper.toHistoryEntity(savedProductionOrder);
        historyService.saveHistory(historyEntity);
        return savedProductionOrder;
    }

    @Transactional(value = "mssqlTransactionManager")
    public ProductionOrder updateStatusProductionOrder(H2TransReportVo vo) {
        log.info("updateStatusProductionOrder");
        Optional<ProductionOrder> optionalProductionOrder = productionOrderRepository.findByH2OrderDpLineId(vo.getH2OrderDpLineId());
        if(optionalProductionOrder.isEmpty()){
            throw new RuntimeException("ProductionOrder를 찾을 수 없습니다. (요청 ID: " + vo.getH2OrderDpLineId() + ")");
        }

        ProductionOrder productionOrder = optionalProductionOrder.get();
        // 1. NullPointerException 방지를 위한 실적 수량 안전장치 처리
        BigDecimal actQty = vo.getActQty();
        if (actQty == null) {
            actQty = BigDecimal.ZERO;
        }

        if(vo.getStatus() == GALProductionStatus.UNPACK_STARTED){
            BigDecimal startQuantity = productionOrder.getStartedQuantity();
            if(startQuantity == null){
                // 2. new 연산자 배제하고 전역 캐싱 상수 활용
                startQuantity = BigDecimal.ZERO;
            }
            BigDecimal resultQuantity = startQuantity.add(actQty);
            productionOrder.setStartedQuantity(resultQuantity);
        }
        else if(vo.getStatus() == GALProductionStatus.UNPACK_ENDED){
            BigDecimal endQuantity = productionOrder.getEndedQuantity();
            if(endQuantity == null){
                endQuantity = BigDecimal.ZERO;
            }
            BigDecimal resultQuantity = endQuantity.add(actQty);

            // 3. 버그 수정: setStartedQuantity에서 setEndedQuantity로 정정
            productionOrder.setEndedQuantity(resultQuantity);
        }
        productionOrder.setReportState( vo.getStatus().name());
        ProductionOrder savedProductionOrder = productionOrderRepository.save(productionOrder);
        ProductionOrderHistoryEntity historyEntity = productionOrderMapper.toHistoryEntity(savedProductionOrder);
        historyService.saveHistory(historyEntity);
        return savedProductionOrder;
    }

    @Transactional(value = "mssqlTransactionManager", readOnly = true)
    public Page<ProductionOrderSummary> findProductionOrderSummaryByCondition(ProductionOrderSummarySearchCondition condition, Pageable pageable) {
        return productionOrderRepository.findProductionOrderSummaryByCondition(condition,pageable);
    }

    @Transactional(value = "mssqlTransactionManager", readOnly = true)
    public Page<ProductionOrderResponse> findProductionOrderByCondition(ProductionOrderSearchCondition condition, Pageable pageable) {
        Page<ProductionOrderResponse> page = productionOrderRepository.findProductionOrderByCondition(condition, pageable);
        List<ProductionOrderResponse> content = page.getContent();
        if (content.isEmpty()) {
            return page;
        }

        Set<String> itemNameSet = new HashSet<>();
        for (ProductionOrderResponse item : content) {
            if (item.getItemName() != null && !item.getItemName().trim().isEmpty()) {
                itemNameSet.add(item.getItemName().trim());
            }
        }

        if (!itemNameSet.isEmpty()) {
            List<String> itemNames = new ArrayList<>(itemNameSet);
            List<ZoneMapping> mappings = zoneMappingRepository.findByItemNameIn(itemNames);
            Map<String, String> defaultZoneMap = new HashMap<>();
            for (ZoneMapping mapping : mappings) {
                if (mapping.getItemName() != null && mapping.getZoneName() != null) {
                    if (!defaultZoneMap.containsKey(mapping.getItemName())) {
                        defaultZoneMap.put(mapping.getItemName(), mapping.getZoneName());
                    }
                }
            }

            for (ProductionOrderResponse item : content) {
                if (item.getItemName() != null) {
                    String trimmedItemName = item.getItemName().trim();
                    if (defaultZoneMap.containsKey(trimmedItemName)) {
                        item.setDefaultZoneName(defaultZoneMap.get(trimmedItemName));
                    }
                }
            }
        }

        return page;
    }

    @Transactional(value = "mssqlTransactionManager", readOnly = true)
    public Page<ProductionOrderHistory> findProductionOrderHistoryByCondition(ProductionOrderHistorySearchCondition condition, Pageable pageable) {
        return productionOrderRepository.findProductionOrderHistoryByCondition(condition,pageable);
    }

    @Transactional(value = "mssqlTransactionManager")
    public List<ProductionOrder> findByProductionOrderStateAndProductionOrderTypeInOrderByCreateTimeAsc(
            String productionOrderState,
            List<String> productionOrderType
    ){
        return productionOrderRepository.findByProductionOrderStateAndProductionOrderTypeInOrderByCreateTimeAsc(productionOrderState,productionOrderType);
    }

    @Transactional(value = "mssqlTransactionManager", readOnly = true)
    public Optional<ProductionOrder> findByH2OrderDpLineId(Long h2orderDPLineId) {
        return productionOrderRepository.findByH2OrderDpLineId(h2orderDPLineId);
    }

    @Transactional(value = "mssqlTransactionManager")
    public Optional<ProductionOrder> findById(Long id){
        return productionOrderRepository.findById(id);
    }

    @Transactional(value = "mssqlTransactionManager")
    public ProductionOrder save(ProductionOrder productionOrder){
        return productionOrderRepository.save(productionOrder);
    }

    @Transactional(value = "mssqlTransactionManager", readOnly = true)
    public Page<DailyProductionSummaryResponse> getDailyProductionSummary(LocalDate targetDate) {
        return productionOrderRepository.getDailyProductionSummary(targetDate);
    }

    @Transactional(value = "mssqlTransactionManager", readOnly = true)
    public Page<DueDateOrderSummaryResponse> getDueDateOrderSummary(LocalDate dueDate, String productionOrderType) {
        return productionOrderRepository.getDueDateOrderSummary(dueDate, productionOrderType);
    }

    @Transactional(value = "mssqlTransactionManager", readOnly = true)
    public Page<EquipmentProductionCountResponse> getEquipmentProductionCounts(LocalDate targetDate, Pageable pageable) {
        return productionOrderRepository.getEquipmentProductionCounts(targetDate, pageable);
    }

    @Transactional(value = "mssqlTransactionManager", readOnly = true)
    public ProductionOrder findProductionOrderById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("조회할 ProductionOrder ID가 유효하지 않습니다.");
        }
        Optional<ProductionOrder> optional = productionOrderRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("해당 ProductionOrder가 존재하지 않습니다. ID: " + id);
        }
        return optional.get();
    }

    @Transactional(value = "mssqlTransactionManager")
    public ProductionOrder createProductionOrder(ProductionOrderCreateRequestDto dto) {
        if (dto == null || dto.getOrderId() == null || dto.getOrderId().trim().isEmpty()) {
            throw new IllegalArgumentException("오더 ID는 필수 입력 항목입니다.");
        }

        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "ProductionOrderCreated";
        String eventUser = (dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto.getEventComment() != null)
                ? dto.getEventComment().trim() : "ProductionOrder created";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        ProductionOrderCreateCommand command = ProductionOrderCreateCommand.builder()
                .transactionInfo(tx)
                .orderId(dto.getOrderId().trim())
                .orderLineNumber(dto.getOrderLineNumber())
                .lotName(dto.getLotName())
                .lotGroupName(dto.getLotGroupName())
                .description(dto.getDescription())
                .itemName(dto.getItemName())
                .recipeName(dto.getRecipeName())
                .carrierName(dto.getCarrierName())
                .idocId(parseOptionalLong(dto.getIdocId()))
                .h2OrderDpLineId(parseOptionalLong(dto.getH2OrderDpLineId()))
                .galKey(dto.getGalKey())
                .mngKey(parseOptionalLong(dto.getMngKey()))
                .productionOrderType(dto.getProductionOrderType())
                .productionOrderState(dto.getProductionOrderState())
                .reportState(dto.getReportState())
                .holdState(dto.getHoldState())
                .reasonCode(dto.getReasonCode())
                .equipmentName(dto.getEquipmentName())
                .planQuantity(dto.getPlanQuantity())
                .releasedQuantity(dto.getReleasedQuantity())
                .startedQuantity(dto.getStartedQuantity())
                .endedQuantity(dto.getEndedQuantity())
                .scrappedQuantity(dto.getScrappedQuantity())
                .materialLotName(dto.getMaterialLotName())
                .galOrderId(dto.getGalOrderId())
                .createTime(dto.getCreateTime() != null ? dto.getCreateTime() : tx.eventTime())
                .releaseTime(dto.getReleaseTime())
                .completeTime(dto.getCompleteTime())
                .validationTime(dto.getValidationTime())
                .createUser(dto.getCreateUser() != null ? dto.getCreateUser() : eventUser)
                .releaseUser(dto.getReleaseUser())
                .completeUser(dto.getCompleteUser())
                .dueDate(dto.getDueDate())
                .build();

        ProductionOrder saved = productionOrderRepository.save(ProductionOrder.create(command));
        ProductionOrderHistoryEntity historyEntity = productionOrderMapper.toHistoryEntity(saved);
        historyService.saveHistory(historyEntity);
        return saved;
    }

    @Transactional(value = "mssqlTransactionManager")
    public ProductionOrder updateProductionOrder(Long id, ProductionOrderUpdateRequestDto dto) {
        if (id == null || dto == null) {
            throw new IllegalArgumentException("수정할 ProductionOrder ID 또는 정보가 유효하지 않습니다.");
        }
        Optional<ProductionOrder> optional = productionOrderRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("수정할 대상 ProductionOrder가 존재하지 않습니다. ID: " + id);
        }

        ProductionOrder order = optional.get();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "ProductionOrderModified";
        String eventUser = (dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto.getEventComment() != null)
                ? dto.getEventComment().trim() : "ProductionOrder modified";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        ProductionOrderUpdateCommand command = ProductionOrderUpdateCommand.builder()
                .transactionInfo(tx)
                .lotName(dto.getLotName())
                .lotGroupName(dto.getLotGroupName())
                .description(dto.getDescription())
                .itemName(dto.getItemName())
                .recipeName(dto.getRecipeName())
                .carrierName(dto.getCarrierName())
                .idocId(parseOptionalLong(dto.getIdocId()))
                .h2OrderDpLineId(parseOptionalLong(dto.getH2OrderDpLineId()))
                .galKey(dto.getGalKey())
                .mngKey(parseOptionalLong(dto.getMngKey()))
                .productionOrderType(dto.getProductionOrderType())
                .productionOrderState(dto.getProductionOrderState())
                .reportState(dto.getReportState())
                .holdState(dto.getHoldState())
                .reasonCode(dto.getReasonCode())
                .equipmentName(dto.getEquipmentName())
                .planQuantity(dto.getPlanQuantity())
                .releasedQuantity(dto.getReleasedQuantity())
                .startedQuantity(dto.getStartedQuantity())
                .endedQuantity(dto.getEndedQuantity())
                .scrappedQuantity(dto.getScrappedQuantity())
                .materialLotName(dto.getMaterialLotName())
                .galOrderId(dto.getGalOrderId())
                .releaseTime(dto.getReleaseTime())
                .completeTime(dto.getCompleteTime())
                .validationTime(dto.getValidationTime())
                .releaseUser(dto.getReleaseUser())
                .completeUser(dto.getCompleteUser())
                .dueDate(dto.getDueDate())
                .build();

        order.update(command);
        ProductionOrder updated = productionOrderRepository.save(order);
        ProductionOrderHistoryEntity historyEntity = productionOrderMapper.toHistoryEntity(updated);
        historyService.saveHistory(historyEntity);
        return updated;
    }

    @Transactional(value = "mssqlTransactionManager")
    public void deleteProductionOrder(Long id, String eventUser, String eventComment) {
        if (id == null) {
            return;
        }
        Optional<ProductionOrder> optional = productionOrderRepository.findById(id);
        if (optional.isEmpty()) {
            throw new IllegalArgumentException("삭제할 대상 ProductionOrder가 존재하지 않습니다. ID: " + id);
        }

        ProductionOrder order = optional.get();
        String user = (eventUser != null && !eventUser.trim().isEmpty()) ? eventUser.trim() : "SYSTEM";
        String comment = (eventComment != null && !eventComment.trim().isEmpty()) ? eventComment.trim() : "ProductionOrder deleted";
        TransactionInfo tx = TransactionInfo.now("ProductionOrderDeleted", user, comment);

        order.delete(tx);
        ProductionOrderHistoryEntity historyEntity = productionOrderMapper.toHistoryEntity(order);
        historyService.saveHistory(historyEntity);

        productionOrderRepository.deleteById(id);
    }

    @Transactional(value = "mssqlTransactionManager")
    public void deleteProductionOrders(List<Long> ids, ProductionOrderDeleteRequestDto dto) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        List<ProductionOrder> targets = productionOrderRepository.findAllById(ids);
        if (targets.isEmpty()) {
            return;
        }

        String eventName = (dto != null && dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : "ProductionOrderDeleted";
        String eventUser = (dto != null && dto.getEventUser() != null && !dto.getEventUser().trim().isEmpty())
                ? dto.getEventUser().trim() : "SYSTEM";
        String eventComment = (dto != null && dto.getEventComment() != null && !dto.getEventComment().trim().isEmpty())
                ? dto.getEventComment().trim() : "Batch ProductionOrders deleted";

        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        for (ProductionOrder target : targets) {
            target.delete(tx);
            ProductionOrderHistoryEntity historyEntity = productionOrderMapper.toHistoryEntity(target);
            historyService.saveHistory(historyEntity);
        }

        productionOrderRepository.deleteAllByIdInBatch(ids);
    }

    private Long parseOptionalLong(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return Long.parseLong(value.trim());
    }

    @Transactional(value = "mssqlTransactionManager")
    public void holdProductionOrder(Long id, ProductionOrderHoldRequestDto dto) {
        Long productionOrderId;
        try {
            productionOrderId = Long.parseLong(dto.getId().trim());
        } catch (NumberFormatException e) {
            throw new RuntimeException("invalid lot id: " + dto.getId().trim());
        }
        String eventUser = dto.getEventUser();
        String eventComment = dto.getEventComment();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : EventName.HOLD.getValue();
        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        Optional<ProductionOrder> optionalProductionOrder = productionOrderRepository.findById(productionOrderId);
        if(optionalProductionOrder.isEmpty()){
            throw new RuntimeException("not Found ProductionOrder");
        }

        ProductionOrder productionOrder = optionalProductionOrder.get();
        HoldCommand command
                = HoldCommand
                .builder()
                .transactionInfo(tx)
                .build();
        productionOrder.hold(command);
        productionOrder = productionOrderRepository.save(productionOrder);
        ProductionOrderHistoryEntity historyEntity = productionOrderMapper.toHistoryEntity(productionOrder);
        historyService.saveHistory(historyEntity);
    }

    @Transactional(value = "mssqlTransactionManager")
    public void releaseProductionOrder(Long id, ProductionOrderReleaseRequestDto dto) {
        Long productionOrderId;
        try {
            productionOrderId = Long.parseLong(dto.getId().trim());
        } catch (NumberFormatException e) {
            throw new RuntimeException("invalid lot id: " + dto.getId().trim());
        }
        String eventUser = dto.getEventUser();
        String eventComment = dto.getEventComment();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : EventName.HOLD_RELEASE.getValue();
        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        Optional<ProductionOrder> optionalProductionOrder = productionOrderRepository.findById(productionOrderId);
        if(optionalProductionOrder.isEmpty()){
            throw new RuntimeException("not Found ProductionOrder");
        }

        ProductionOrder productionOrder = optionalProductionOrder.get();
        HoldReleaseCommand command
                = HoldReleaseCommand
                .builder()
                .transactionInfo(tx)
                .build();
        productionOrder.releaseHold(command);
        productionOrder = productionOrderRepository.save(productionOrder);
        ProductionOrderHistoryEntity historyEntity = productionOrderMapper.toHistoryEntity(productionOrder);
        historyService.saveHistory(historyEntity);
    }

    @Transactional(value = "mssqlTransactionManager")
    public void assignContainer(Long productionOrderId, ProductionOrderContainerAssignRequestDto dto) {
        // find by Production Order
        // find Carrier by CarrierName
        // find Lot by CarrierName
        // lot allocated Production Order
        Long id;
        try {
            id = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            throw new RuntimeException("invalid lot id: " + dto.getProductionOrderId().trim());
        }
        String carrierName = dto.getCarrierName();
        Integer seq = dto.getSeq();
        String eventUser = dto.getEventUser();
        String eventComment = dto.getEventComment();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : EventName.ASSIGN_ORDER.getValue();
        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);
        Optional<ProductionOrder> optionalProductionOrder = productionOrderRepository.findById(id);
        if(optionalProductionOrder.isEmpty()){
            throw new RuntimeException("not Found ProductionOrder");
        }
        ProductionOrder productionOrder = optionalProductionOrder.get();
        Optional<Carrier> optionalCarrier = carrierRepository.findByCarrierName(carrierName);
        if(optionalCarrier.isEmpty()){
            throw new RuntimeException("not Found Carrier");
        }
        Carrier carrier = optionalCarrier.get();
        Optional<Lot> optionalLot = lotRepository.findByCarrierName(carrier.getCarrierName());
        if(optionalLot.isEmpty()){
            throw new RuntimeException("not Found Lot");
        }
        Lot lot = optionalLot.get();
        AllocatedCommand command =
                AllocatedCommand
                        .builder()
                        .orderId(productionOrder.getOrderId())
                        .orderLineNumber(productionOrder.getOrderLineNumber())
                        .productionOrderId(productionOrder.getId())
                        .seq(seq)
                        .productionStatus(ProductionStatus.ALLOCATED.getValue())
                        .build();
        lot.allocated(command);
        lot = lotRepository.save(lot);
        LotHistoryEntity lotHistoryEntity = lotMapper.toHistoryEntity(lot);
        historyService.saveHistory(lotHistoryEntity);

    }

    @Transactional(value = "mssqlTransactionManager")
    public void deassignContainer(Long productionOrderId, ProductionOrderContainerDeassignRequestDto dto) {
        // find by Production Order
        // find Carrier by CarrierName
        // find Lot by CarrierName
        // lot allocated Production Order
        Long id;
        try {
            id = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            throw new RuntimeException("invalid lot id: " + dto.getProductionOrderId().trim());
        }
        String carrierName = dto.getCarrierName();
        String eventUser = dto.getEventUser();
        String eventComment = dto.getEventComment();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : EventName.DE_ASSIGN_ORDER.getValue();
        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);
        Optional<ProductionOrder> optionalProductionOrder = productionOrderRepository.findById(id);
        if(optionalProductionOrder.isEmpty()){
            throw new RuntimeException("not Found ProductionOrder");
        }
        ProductionOrder productionOrder = optionalProductionOrder.get();
        Optional<Carrier> optionalCarrier = carrierRepository.findByCarrierName(carrierName);
        if(optionalCarrier.isEmpty()){
            throw new RuntimeException("not Found Carrier");
        }
        Carrier carrier = optionalCarrier.get();
        Optional<Lot> optionalLot = lotRepository.findByCarrierName(carrier.getCarrierName());
        if(optionalLot.isEmpty()){
            throw new RuntimeException("not Found Lot");
        }
        Lot lot = optionalLot.get();
        AllocatedCommand command =
                AllocatedCommand
                        .builder()
                        .orderId(productionOrder.getGalOrderId())
                        .orderLineNumber(productionOrder.getOrderLineNumber())
                        .productionOrderId(productionOrder.getId())
                        .productionStatus(ProductionStatus.ALLOCATED.getValue())
                        .build();
        lot.allocatedCancel(command);
        lot = lotRepository.save(lot);
        LotHistoryEntity lotHistoryEntity = lotMapper.toHistoryEntity(lot);
        historyService.saveHistory(lotHistoryEntity);
    }

    @Transactional(value = "mssqlTransactionManager")
    public void assignLot(Long productionOrderId, ProductionOrderLotAssignRequestDto dto) {
        if (dto == null || dto.getLotNames() == null || dto.getLotNames().isEmpty()) {
            throw new RuntimeException("lotNames is empty");
        }
        Long id = productionOrderId;
        if (id == null) {
            if (dto.getProductionOrderId() == null) {
                throw new RuntimeException("invalid productionOrderId");
            }
            try {
                id = Long.parseLong(dto.getProductionOrderId().trim());
            } catch (NumberFormatException e) {
                throw new RuntimeException("invalid productionOrderId: " + dto.getProductionOrderId().trim());
            }
        }

        Integer seq = dto.getSeq();
        String eventUser = dto.getEventUser();
        String eventComment = dto.getEventComment();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : EventName.ASSIGN_ORDER.getValue();
        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        Optional<ProductionOrder> optionalProductionOrder = productionOrderRepository.findById(id);
        if (optionalProductionOrder.isEmpty()) {
            throw new RuntimeException("not Found ProductionOrder");
        }
        ProductionOrder productionOrder = optionalProductionOrder.get();

        for (String lotName : dto.getLotNames()) {
            if (lotName == null || lotName.trim().isEmpty()) {
                continue;
            }
            Optional<Lot> optionalLot = lotRepository.findByLotName(lotName.trim());
            if (optionalLot.isEmpty()) {
                throw new RuntimeException("not Found Lot: " + lotName);
            }
            Lot lot = optionalLot.get();

            AllocatedCommand command = AllocatedCommand.builder()
                    .transactionInfo(tx)
                    .orderId(productionOrder.getOrderId())
                    .orderLineNumber(productionOrder.getOrderLineNumber())
                    .productionOrderId(productionOrder.getId())
                    .seq(seq)
                    .productionStatus(ProductionStatus.ALLOCATED.getValue())
                    .build();

            lot.allocated(command);
            lot = lotRepository.save(lot);
            LotHistoryEntity lotHistoryEntity = lotMapper.toHistoryEntity(lot);
            historyService.saveHistory(lotHistoryEntity);
        }
    }

    @Transactional(value = "mssqlTransactionManager")
    public void deassignLot(Long productionOrderId, ProductionOrderLotDeassignRequestDto dto) {
        if (dto == null || dto.getLotNames() == null || dto.getLotNames().isEmpty()) {
            throw new RuntimeException("lotNames is empty");
        }
        Long id = productionOrderId;
        if (id == null) {
            if (dto.getProductionOrderId() == null) {
                throw new RuntimeException("invalid productionOrderId");
            }
            try {
                id = Long.parseLong(dto.getProductionOrderId().trim());
            } catch (NumberFormatException e) {
                throw new RuntimeException("invalid productionOrderId: " + dto.getProductionOrderId().trim());
            }
        }

        String eventUser = dto.getEventUser();
        String eventComment = dto.getEventComment();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : EventName.DE_ASSIGN_ORDER.getValue();
        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        Optional<ProductionOrder> optionalProductionOrder = productionOrderRepository.findById(id);
        if (optionalProductionOrder.isEmpty()) {
            throw new RuntimeException("not Found ProductionOrder");
        }
        ProductionOrder productionOrder = optionalProductionOrder.get();

        for (String lotName : dto.getLotNames()) {
            if (lotName == null || lotName.trim().isEmpty()) {
                continue;
            }
            Optional<Lot> optionalLot = lotRepository.findByLotName(lotName.trim());
            if (optionalLot.isEmpty()) {
                throw new RuntimeException("not Found Lot: " + lotName);
            }
            Lot lot = optionalLot.get();

            AllocatedCommand command = AllocatedCommand.builder()
                    .transactionInfo(tx)
                    .orderId(productionOrder.getGalOrderId())
                    .orderLineNumber(productionOrder.getOrderLineNumber())
                    .productionOrderId(productionOrder.getId())
                    .productionStatus(ProductionStatus.ALLOCATED.getValue())
                    .build();

            lot.allocatedCancel(command);
            lot = lotRepository.save(lot);
            LotHistoryEntity lotHistoryEntity = lotMapper.toHistoryEntity(lot);
            historyService.saveHistory(lotHistoryEntity);
        }
    }

    @Transactional(value = "mssqlTransactionManager")
    public void modifyContainerSequence(Long productionOrderId, ProductionOrderContainerSeqModifyRequestDto dto) {

        List<ProductionOrderContainerSeqModifyRequestDto.ContainerSeqItem> containers = dto.getContainers();
        Long id;
        try {
            id = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            throw new RuntimeException("invalid lot id: " + dto.getProductionOrderId().trim());
        }
        String eventUser = dto.getEventUser();
        String eventComment = dto.getEventComment();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : EventName.DE_ASSIGN_ORDER.getValue();
        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        Optional<ProductionOrder> optionalProductionOrder = productionOrderRepository.findById(id);
        if(optionalProductionOrder.isEmpty()){
            throw new RuntimeException("not Found ProductionOrder");
        }
        ProductionOrder productionOrder = optionalProductionOrder.get();
        for(ProductionOrderContainerSeqModifyRequestDto.ContainerSeqItem containerSeqItem : containers){
            String carrierName = containerSeqItem.getCarrierName();
            Integer seq = containerSeqItem.getSeq();
            Optional<Carrier> optionalCarrier = carrierRepository.findByCarrierName(carrierName);
            if(optionalCarrier.isEmpty()){
                throw new RuntimeException("not Found Carrier");
            }
            Carrier carrier = optionalCarrier.get();
            Optional<Lot> optionalLot = lotRepository.findByCarrierName(carrier.getCarrierName());
            if(optionalLot.isEmpty()){
                throw new RuntimeException("not Found Lot");
            }
            Lot lot = optionalLot.get();
            AllocatedCommand command =
                    AllocatedCommand
                            .builder()
                            .orderId(productionOrder.getGalOrderId())
                            .orderLineNumber(productionOrder.getOrderLineNumber())
                            .productionOrderId(productionOrder.getId())
                            .seq(seq)
                            .productionStatus(ProductionStatus.ALLOCATED.getValue())
                            .build();
            lot.allocated(command);
            lot = lotRepository.save(lot);
            LotHistoryEntity lotHistoryEntity = lotMapper.toHistoryEntity(lot);
            historyService.saveHistory(lotHistoryEntity);
        }

    }

    @Transactional(value = "mssqlTransactionManager")
    public void startProductionOrderByContainer(Long productionOrderId, ProductionOrderContainerStartRequestDto dto) {

        Long id;
        try {
            id = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            throw new RuntimeException("invalid lot id: " + dto.getProductionOrderId().trim());
        }
        String carrierName = dto.getCarrierName();
        String eventUser = dto.getEventUser();
        String eventComment = dto.getEventComment();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : EventName.JOB_STARTED.getValue();
        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        Optional<ProductionOrder> optionalProductionOrder = productionOrderRepository.findById(id);
        if(optionalProductionOrder.isEmpty()){
            throw new RuntimeException("not Found ProductionOrder");
        }
        ProductionOrder productionOrder = optionalProductionOrder.get();
        Optional<Carrier> optionalCarrier = carrierRepository.findByCarrierName(carrierName);
        if(optionalCarrier.isEmpty()){
            throw new RuntimeException("not Found Carrier");
        }
        Carrier carrier = optionalCarrier.get();
        Optional<Lot> optionalLot = lotRepository.findByCarrierName(carrier.getCarrierName());
        if(optionalLot.isEmpty()){
            throw new RuntimeException("not Found Lot");
        }
        Lot lot = optionalLot.get();

        BaseMessage<ProcessJobStartedBody> message = new BaseMessage<>();
        message.setMessageName(MessageList.PROCESS_JOB_STARTED.getMessageName());
        message.setTransactionId(message.getTransactionId());
        message.setMessageFrom(SystemName.MNG.getValue());
        message.setMessageOwner(eventUser);
        message.setMessageTo(SystemName.MNG.getValue());
        message.setEventTime(message.getEventTime());
        message.setResultMessage("");
        message.setResultCode(ResultCode.OK.getValue());
        ProcessJobStartedBody body =
                ProcessJobStartedBody
                        .builder()
                        .equipmentName(productionOrder.getEquipmentName())
                        .carrierName(carrier.getCarrierName())
                        .productionOrderId(productionOrder.getId().toString())
                        .orderId(productionOrder.getOrderId())
                        .orderLineNumber(productionOrder.getOrderLineNumber())
                        .quantity(lot.getQuantity())
                        .lotName(lot.getLotName())
                        .itemName(productionOrder.getItemName())
                        .build();
        message.setBody(body);
        processJobService.processJobStarted(message);
    }

    @Transactional(value = "mssqlTransactionManager")
    public void endProductionOrderByContainer(Long productionOrderId, ProductionOrderContainerEndRequestDto dto) {
        Long id;
        try {
            id = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            throw new RuntimeException("invalid lot id: " + dto.getProductionOrderId().trim());
        }
        String carrierName = dto.getCarrierName();
        String eventUser = dto.getEventUser();
        String eventComment = dto.getEventComment();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : EventName.JOB_ENDED.getValue();
        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        Optional<ProductionOrder> optionalProductionOrder = productionOrderRepository.findById(id);
        if(optionalProductionOrder.isEmpty()){
            throw new RuntimeException("not Found ProductionOrder");
        }
        ProductionOrder productionOrder = optionalProductionOrder.get();
        Optional<Carrier> optionalCarrier = carrierRepository.findByCarrierName(carrierName);
        if(optionalCarrier.isEmpty()){
            throw new RuntimeException("not Found Carrier");
        }
        Carrier carrier = optionalCarrier.get();
        Optional<Lot> optionalLot = lotRepository.findByCarrierName(carrier.getCarrierName());
        if(optionalLot.isEmpty()){
            throw new RuntimeException("not Found Lot");
        }
        Lot lot = optionalLot.get();

        List<LotName> lotNameList = new ArrayList<>();
        LotName lotName = new LotName();
        lotName.setLotName(lot.getLotName());
        lotNameList.add(lotName);

        BaseMessage<ProcessJobEndedBody> message = new BaseMessage<>();
        message.setMessageName(MessageList.PROCESS_JOB_ENDED.getMessageName());
        message.setTransactionId(message.getTransactionId());
        message.setMessageFrom(SystemName.MNG.getValue());
        message.setMessageOwner(eventUser);
        message.setMessageTo(SystemName.MNG.getValue());
        message.setEventTime(message.getEventTime());
        message.setResultMessage("");
        message.setResultCode(ResultCode.OK.getValue());
        ProcessJobEndedBody body =
                ProcessJobEndedBody
                        .builder()
                        .equipmentName(productionOrder.getEquipmentName())
                        .carrierName(carrier.getCarrierName())
                        .productionOrderId(productionOrder.getId().toString())
                        .orderId(productionOrder.getOrderId())
                        .orderLineNumber(productionOrder.getOrderLineNumber())
                        .quantity(lot.getQuantity())
                        .lotNameList(lotNameList)
                        .itemName(productionOrder.getItemName())
                        .build();
        message.setBody(body);
        processJobService.processJobEnded(message);
    }

    @Transactional(value = "mssqlTransactionManager")
    public void startProductionOrderByLot(Long productionOrderId, ProductionOrderLotStartRequestDto dto) {
        Long id;
        try {
            id = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            throw new RuntimeException("invalid lot id: " + dto.getProductionOrderId().trim());
        }
        List<String> lotNames = dto.getLotNames();
        String eventUser = dto.getEventUser();
        String eventComment = dto.getEventComment();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : EventName.JOB_STARTED.getValue();
        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        Optional<ProductionOrder> optionalProductionOrder = productionOrderRepository.findById(id);
        if(optionalProductionOrder.isEmpty()){
            throw new RuntimeException("not Found ProductionOrder");
        }
        ProductionOrder productionOrder = optionalProductionOrder.get();


        for(String lotName : lotNames){
            Optional<Lot> optionalLot = lotRepository.findByLotName(lotName);
            if(optionalLot.isEmpty()){
                throw new RuntimeException("not Found Lot");
            }
            Lot lot = optionalLot.get();
            BaseMessage<ProcessJobStartedBody> message = new BaseMessage<>();
            message.setMessageName(MessageList.PROCESS_JOB_STARTED.getMessageName());
            message.setTransactionId(message.getTransactionId());
            message.setMessageFrom(SystemName.MNG.getValue());
            message.setMessageOwner(eventUser);
            message.setMessageTo(SystemName.MNG.getValue());
            message.setEventTime(message.getEventTime());
            message.setResultMessage("");
            message.setResultCode(ResultCode.OK.getValue());
            ProcessJobStartedBody body =
                    ProcessJobStartedBody
                            .builder()
                            .equipmentName(productionOrder.getEquipmentName())
                            .carrierName(lot.getCarrierName())
                            .productionOrderId(productionOrder.getId().toString())
                            .orderId(productionOrder.getOrderId())
                            .orderLineNumber(productionOrder.getOrderLineNumber())
                            .quantity(lot.getQuantity())
                            .lotName(lot.getLotName())
                            .itemName(productionOrder.getItemName())
                            .build();
            message.setBody(body);
            processJobService.processJobStarted(message);
        }
    }

    @Transactional(value = "mssqlTransactionManager")
    public void endProductionOrderByLot(Long productionOrderId, ProductionOrderLotEndRequestDto dto) {
        Long id;
        try {
            id = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            throw new RuntimeException("invalid lot id: " + dto.getProductionOrderId().trim());
        }
        List<String> lotNames = dto.getLotNames();
        String eventUser = dto.getEventUser();
        String eventComment = dto.getEventComment();
        String eventName = (dto.getEventName() != null && !dto.getEventName().trim().isEmpty())
                ? dto.getEventName().trim() : EventName.JOB_ENDED.getValue();
        TransactionInfo tx = TransactionInfo.now(eventName, eventUser, eventComment);

        Optional<ProductionOrder> optionalProductionOrder = productionOrderRepository.findById(id);
        if(optionalProductionOrder.isEmpty()){
            throw new RuntimeException("not Found ProductionOrder");
        }
        ProductionOrder productionOrder = optionalProductionOrder.get();

        for(String lotName : lotNames){
            Optional<Lot> optionalLot = lotRepository.findByLotName(lotName);
            if(optionalLot.isEmpty()){
                throw new RuntimeException("not Found Lot");
            }
            Lot lot = optionalLot.get();

            List<LotName> lotNameList = new ArrayList<>();
            LotName lotNameObj = new LotName();
            lotNameObj.setLotName(lot.getLotName());
            lotNameList.add(lotNameObj);


            BaseMessage<ProcessJobEndedBody> message = new BaseMessage<>();
            message.setMessageName(MessageList.PROCESS_JOB_ENDED.getMessageName());
            message.setTransactionId(message.getTransactionId());
            message.setMessageFrom(SystemName.MNG.getValue());
            message.setMessageOwner(eventUser);
            message.setMessageTo(SystemName.MNG.getValue());
            message.setEventTime(message.getEventTime());
            message.setResultMessage("");
            message.setResultCode(ResultCode.OK.getValue());
            ProcessJobEndedBody body =
                    ProcessJobEndedBody
                            .builder()
                            .equipmentName(productionOrder.getEquipmentName())
                            .carrierName(lot.getCarrierName())
                            .productionOrderId(productionOrder.getId().toString())
                            .orderId(productionOrder.getOrderId())
                            .orderLineNumber(productionOrder.getOrderLineNumber())
                            .quantity(lot.getQuantity())
                            .lotNameList(lotNameList)
                            .itemName(productionOrder.getItemName())
                            .build();
            message.setBody(body);
            processJobService.processJobEnded(message);
        }
    }

}