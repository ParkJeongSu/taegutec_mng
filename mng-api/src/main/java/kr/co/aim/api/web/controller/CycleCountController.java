package kr.co.aim.api.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.co.aim.api.dto.powder.CycleCountAdjustRequestDto;
import kr.co.aim.api.dto.powder.CycleCountEndRequestDto;
import kr.co.aim.api.dto.powder.CycleCountStartRequestDto;
import kr.co.aim.api.service.CycleCountService;
import kr.co.aim.common.annotation.ResponseAnnotation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "MNG 재고실사 관리", description = "MNG 재고실사(Cycle Count) 관련 API")
@RestController
@RequestMapping("/api/v1/mng/cycle-count")
@RequiredArgsConstructor
@Slf4j
@ResponseAnnotation
@Profile("web")
@ConditionalOnProperty(name = "factory.type", havingValue = "powder")
public class CycleCountController {

    private final CycleCountService cycleCountService;

    @Operation(summary = "Cycle Count Start", description = "재고실사 작업 시작")
    @PostMapping("/start")
    public ResponseEntity<String> startCycleCount(@RequestBody CycleCountStartRequestDto dto) {
        if (dto == null || dto.getProductionOrderId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longProductionOrderId;
        try {
            longProductionOrderId = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        cycleCountService.startCycleCount(longProductionOrderId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Cycle Count End", description = "재고실사 작업 완료")
    @PostMapping("/end")
    public ResponseEntity<String> endCycleCount(@RequestBody CycleCountEndRequestDto dto) {
        if (dto == null || dto.getProductionOrderId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longProductionOrderId;
        try {
            longProductionOrderId = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        cycleCountService.endCycleCount(longProductionOrderId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Cycle Count Adjust", description = "재고실사 수량 조정")
    @PostMapping("/adjust")
    public ResponseEntity<String> adjustCycleCount(@RequestBody CycleCountAdjustRequestDto dto) {
        if (dto == null || dto.getProductionOrderId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longProductionOrderId;
        try {
            longProductionOrderId = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        cycleCountService.adjustCycleCount(longProductionOrderId, dto);
        return ResponseEntity.ok("SUCCESS");
    }
}
