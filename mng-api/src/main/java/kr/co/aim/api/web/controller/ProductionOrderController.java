package kr.co.aim.api.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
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
import kr.co.aim.api.service.ProductionOrderService;
import kr.co.aim.common.annotation.ResponseAnnotation;
import kr.co.aim.domain.repository.dto.ProductionOrderDeleteRequestDto;
import kr.co.aim.domain.repository.dto.powder.DailyProductionSummaryResponse;
import kr.co.aim.domain.repository.dto.powder.DueDateOrderSummaryResponse;
import kr.co.aim.domain.repository.dto.powder.EquipmentProductionCountResponse;
import kr.co.aim.domain.repository.dto.powder.ProductionOrderResponse;
import kr.co.aim.domain.model.*;
import kr.co.aim.domain.repository.condition.ProductionOrderHistorySearchCondition;
import kr.co.aim.domain.repository.condition.ProductionOrderSearchCondition;
import kr.co.aim.domain.repository.condition.ProductionOrderSummarySearchCondition;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Tag(name = "MNG ProductionOrder 관리", description = "MNG order관련 API")
@RestController
@RequestMapping("/api/v1/mng/production-order")
@RequiredArgsConstructor
@Slf4j
@ResponseAnnotation
@Profile("web")
@ConditionalOnProperty(name = "factory.type", havingValue = "powder")
public class ProductionOrderController {
    private final ProductionOrderService productionOrderService;

    @Operation(summary = "Production Order", description = "order Info 조회")
    @GetMapping("/summaries")
    public ResponseEntity<Page<ProductionOrderSummary>> getSummaries(
            ProductionOrderSummarySearchCondition condition,
            @PageableDefault(size = 100, sort = "createTime", direction = Sort.Direction.DESC)
            @org.springdoc.core.annotations.ParameterObject
            Pageable pageable
    ) {
        Page<ProductionOrderSummary> reuslt = productionOrderService.findProductionOrderSummaryByCondition(condition,pageable);
        return ResponseEntity.ok(reuslt);
    }

    @Operation(summary = "Production Order 목록 조회", description = "ProductionOrder와 ProductDef(itemName = productDefName 기준 Left Join) 통합 정보를 조회합니다.")
    @GetMapping("")
    public ResponseEntity<Page<ProductionOrderResponse>> getProductionOrder(
            ProductionOrderSearchCondition condition,
            @PageableDefault(size = 100, sort = "createTime", direction = Sort.Direction.DESC)
            @org.springdoc.core.annotations.ParameterObject
            Pageable pageable
    ) {
        Page<ProductionOrderResponse> result = productionOrderService.findProductionOrderByCondition(condition, pageable);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "order history", description = "order history 조회")
    @GetMapping("/history")
    public ResponseEntity<Page<ProductionOrderHistory>> getHistory(
            ProductionOrderHistorySearchCondition condition,
            @org.springdoc.core.annotations.ParameterObject Pageable pageable) {
        Page<ProductionOrderHistory> reuslt = productionOrderService.findProductionOrderHistoryByCondition(condition,pageable);
        return ResponseEntity.ok(reuslt);
    }

    @Operation(summary = "금일 Production Order 수량 종합 현황 조회", description = "지정된 일자(미입력 시 당일) 기준으로 계획, 출고(진행), 시작, 완료, 스크랩 총 수량을 집계합니다.")
    @GetMapping("/statistics/daily-summary")
    public ResponseEntity<Page<DailyProductionSummaryResponse>> getDailyProductionSummary(
            @Parameter(description = "조회 일자 (미입력 시 당일)", example = "2026-09-07")
            @RequestParam(name = "target-date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate targetDate
    ) {
        LocalDate date = (targetDate != null) ? targetDate : LocalDate.now();
        Page<DailyProductionSummaryResponse> result = productionOrderService.getDailyProductionSummary(date);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "설비별 Production Order 수량 집계 조회 (페이징)", description = "지정된 일자(미입력 시 당일) 기준으로 각 설비(EQUIPMENT_NAME)별 계획, 출고(진행), 시작, 완료, 스크랩 수량을 조회합니다.")
    @GetMapping("/statistics/equipments/counts")
    public ResponseEntity<Page<EquipmentProductionCountResponse>> getEquipmentProductionCounts(
            @Parameter(description = "조회 일자 (미입력 시 당일)", example = "2026-09-07")
            @RequestParam(name = "target-date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate targetDate,
            @org.springdoc.core.annotations.ParameterObject Pageable pageable
    ) {
        LocalDate date = (targetDate != null) ? targetDate : LocalDate.now();
        Page<EquipmentProductionCountResponse> result = productionOrderService.getEquipmentProductionCounts(date, pageable);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "납기일(dueDate) 기준 입고/오더 진행 현황 및 완료율 통계 조회", description = "기준 납기일자(미입력 시 당일) 및 오더 유형별 예정 건수, 지연 건수, 미완료 건수, 완료율(%)을 집계합니다.")
    @GetMapping("/statistics/due-date-summary")
    public ResponseEntity<Page<DueDateOrderSummaryResponse>> getDueDateOrderSummary(
            @Parameter(description = "기준 납기일자 (미입력 시 당일)", example = "2026-12-14")
            @RequestParam(name = "dueDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueDate,
            @Parameter(description = "오더 유형 (미입력 시 전체)", example = "MATERIAL_INBOUND")
            @RequestParam(name = "productionOrderType", required = false) String productionOrderType
    ) {
        LocalDate baseDate = (dueDate != null) ? dueDate : LocalDate.now();
        Page<DueDateOrderSummaryResponse> result = productionOrderService.getDueDateOrderSummary(baseDate, productionOrderType);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "Production Order 단건 조회", description = "ID 기준 Production Order 단건 상세 조회")
    @GetMapping("/{id}")
    public ResponseEntity<?> getProductionOrderById(@PathVariable("id") String id) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        ProductionOrder result = productionOrderService.findProductionOrderById(longId);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(result), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Production Order 등록", description = "신규 Production Order 등록 및 PRODUCTION_ORDER_HISTORY 이력 적재")
    @PostMapping("")
    public ResponseEntity<Page<ProductionOrder>> createProductionOrder(@RequestBody ProductionOrderCreateRequestDto dto) {
        ProductionOrder created = productionOrderService.createProductionOrder(dto);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(created), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Production Order 수정", description = "ID 기준 Production Order 정보 수정 및 PRODUCTION_ORDER_HISTORY 이력 적재")
    @PutMapping("/{id}")
    public ResponseEntity<?> updateProductionOrder(
            @PathVariable("id") String id,
            @RequestBody ProductionOrderUpdateRequestDto dto
    ) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        ProductionOrder updated = productionOrderService.updateProductionOrder(longId, dto);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(updated), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Production Order 단건 삭제", description = "ID 기준 Production Order 단건 삭제 및 PRODUCTION_ORDER_HISTORY 삭제 이력 적재")
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteProductionOrder(
            @PathVariable("id") String id,
            @RequestParam(value = "eventUser", required = false, defaultValue = "SYSTEM") String eventUser,
            @RequestParam(value = "eventComment", required = false, defaultValue = "ProductionOrder deleted") String eventComment
    ) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        productionOrderService.deleteProductionOrder(longId, eventUser, eventComment);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Production Order 복수 삭제", description = "선택된 ID 목록 일괄 삭제 및 PRODUCTION_ORDER_HISTORY 삭제 이력 적재")
    @DeleteMapping("/batch-delete")
    public ResponseEntity<String> deleteProductionOrders(@RequestBody ProductionOrderDeleteRequestDto dto) {
        List<Long> longIds = new ArrayList<>();

        if (dto != null && dto.getIds() != null) {
            try {
                for (String id : dto.getIds()) {
                    longIds.add(Long.parseLong(id.trim()));
                }
            } catch (NumberFormatException e) {
                return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
            }
        }
        productionOrderService.deleteProductionOrders(longIds, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Production Order Hold", description = "Production Order 보류(Hold) 처리")
    @PostMapping("/hold")
    public ResponseEntity<String> holdProductionOrder(@RequestBody ProductionOrderHoldRequestDto dto) {
        if (dto == null || dto.getId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longId;
        try {
            longId = Long.parseLong(dto.getId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        productionOrderService.holdProductionOrder(longId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Production Order Release", description = "Production Order 보류 해제(Release) 처리")
    @PostMapping("/release")
    public ResponseEntity<String> releaseProductionOrder(@RequestBody ProductionOrderReleaseRequestDto dto) {
        if (dto == null || dto.getId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longId;
        try {
            longId = Long.parseLong(dto.getId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        productionOrderService.releaseProductionOrder(longId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Container Assign", description = "Production Order에 컨테이너(캐리어) 할당")
    @PostMapping("/container/assign")
    public ResponseEntity<String> assignContainer(@RequestBody ProductionOrderContainerAssignRequestDto dto) {
        if (dto == null || dto.getProductionOrderId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longProductionOrderId;
        try {
            longProductionOrderId = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        productionOrderService.assignContainer(longProductionOrderId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Container Deassign", description = "Production Order에서 컨테이너(캐리어) 할당 해제")
    @PostMapping("/container/deassign")
    public ResponseEntity<String> deassignContainer(@RequestBody ProductionOrderContainerDeassignRequestDto dto) {
        if (dto == null || dto.getProductionOrderId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longProductionOrderId;
        try {
            longProductionOrderId = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        productionOrderService.deassignContainer(longProductionOrderId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Lot Assign", description = "Production Order에 Lot 목록 직접 할당")
    @PostMapping("/lot/assign")
    public ResponseEntity<String> assignLot(@RequestBody ProductionOrderLotAssignRequestDto dto) {
        if (dto == null || dto.getProductionOrderId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        if (dto.getLotNames() == null || dto.getLotNames().isEmpty()) {
            return ResponseEntity.badRequest().body("INVALID_LOT_NAMES");
        }
        Long longProductionOrderId;
        try {
            longProductionOrderId = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        productionOrderService.assignLot(longProductionOrderId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Lot Deassign", description = "Production Order에서 Lot 목록 직접 할당 해제")
    @PostMapping("/lot/deassign")
    public ResponseEntity<String> deassignLot(@RequestBody ProductionOrderLotDeassignRequestDto dto) {
        if (dto == null || dto.getProductionOrderId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        if (dto.getLotNames() == null || dto.getLotNames().isEmpty()) {
            return ResponseEntity.badRequest().body("INVALID_LOT_NAMES");
        }
        Long longProductionOrderId;
        try {
            longProductionOrderId = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        productionOrderService.deassignLot(longProductionOrderId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Start By Lot", description = "Lot 목록 기준 Production Order 작업 시작")
    @PostMapping("/lot/start")
    public ResponseEntity<String> startProductionOrderByLot(@RequestBody ProductionOrderLotStartRequestDto dto) {
        if (dto == null || dto.getProductionOrderId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longProductionOrderId;
        try {
            longProductionOrderId = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        productionOrderService.startProductionOrderByLot(longProductionOrderId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "End By Lot", description = "Lot 목록 기준 Production Order 작업 완료")
    @PostMapping("/lot/end")
    public ResponseEntity<String> endProductionOrderByLot(@RequestBody ProductionOrderLotEndRequestDto dto) {
        if (dto == null || dto.getProductionOrderId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longProductionOrderId;
        try {
            longProductionOrderId = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        productionOrderService.endProductionOrderByLot(longProductionOrderId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Container SEQ Modify", description = "Production Order에 할당된 컨테이너 순번(SEQ) 변경")
    @PostMapping("/container/sequence")
    public ResponseEntity<String> modifyContainerSequence(@RequestBody ProductionOrderContainerSeqModifyRequestDto dto) {
        if (dto == null || dto.getProductionOrderId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longProductionOrderId;
        try {
            longProductionOrderId = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        productionOrderService.modifyContainerSequence(longProductionOrderId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Start By Container", description = "컨테이너 기준 Production Order 작업 시작")
    @PostMapping("/container/start")
    public ResponseEntity<String> startProductionOrderByContainer(@RequestBody ProductionOrderContainerStartRequestDto dto) {
        if (dto == null || dto.getProductionOrderId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longProductionOrderId;
        try {
            longProductionOrderId = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        productionOrderService.startProductionOrderByContainer(longProductionOrderId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "End By Container", description = "컨테이너 기준 Production Order 작업 완료")
    @PostMapping("/container/end")
    public ResponseEntity<String> endProductionOrderByContainer(@RequestBody ProductionOrderContainerEndRequestDto dto) {
        if (dto == null || dto.getProductionOrderId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longProductionOrderId;
        try {
            longProductionOrderId = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        productionOrderService.endProductionOrderByContainer(longProductionOrderId, dto);
        return ResponseEntity.ok("SUCCESS");
    }


}
