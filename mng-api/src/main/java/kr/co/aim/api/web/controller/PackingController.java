package kr.co.aim.api.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.co.aim.api.dto.powder.PackingEndRequestDto;
import kr.co.aim.api.dto.powder.PackingStartRequestDto;
import kr.co.aim.api.service.PackingService;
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

@Tag(name = "MNG Packing 관리", description = "MNG Packing 관련 API")
@RestController
@RequestMapping("/api/v1/mng/packing")
@RequiredArgsConstructor
@Slf4j
@ResponseAnnotation
@Profile("web")
@ConditionalOnProperty(name = "factory.type", havingValue = "powder")
public class PackingController {

    private final PackingService packingService;

    @Operation(summary = "Packing Start", description = "패킹 작업 시작")
    @PostMapping("/packing-start")
    public ResponseEntity<String> packingStart(@RequestBody PackingStartRequestDto dto) {
        if (dto == null || dto.getProductionOrderId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longProductionOrderId;
        try {
            longProductionOrderId = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        packingService.packingStart(longProductionOrderId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Packing End", description = "패킹 작업 완료")
    @PostMapping("/packing-end")
    public ResponseEntity<String> packingEnd(@RequestBody PackingEndRequestDto dto) {
        if (dto == null || dto.getProductionOrderId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longProductionOrderId;
        try {
            longProductionOrderId = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        packingService.packingEnd(longProductionOrderId, dto);
        return ResponseEntity.ok("SUCCESS");
    }
}
