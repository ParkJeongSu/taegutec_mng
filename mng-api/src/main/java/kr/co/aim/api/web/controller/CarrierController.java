package kr.co.aim.api.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.co.aim.api.dto.CarrierCreateRequestDto;
import kr.co.aim.api.dto.CarrierHoldRequestDto;
import kr.co.aim.api.dto.CarrierReleaseRequestDto;
import kr.co.aim.api.dto.CarrierScrapRequestDto;
import kr.co.aim.api.dto.CarrierUnScrapRequestDto;
import kr.co.aim.api.dto.CarrierUpdateRequestDto;
import kr.co.aim.api.service.CarrierService;
import kr.co.aim.common.annotation.ResponseAnnotation;
import kr.co.aim.domain.repository.dto.CarrierDeleteRequestDto;
import kr.co.aim.domain.repository.dto.CarrierLotSearchResultDto;
import kr.co.aim.domain.model.Carrier;
import kr.co.aim.domain.repository.condition.CarrierLotSearchCondition;
import kr.co.aim.domain.repository.condition.CarrierSearchCondition;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Tag(name = "MNG Carrier", description = "MNG Carrier 관련 API")
@RestController
@RequestMapping("/api/v1/mng/carrier")
@RequiredArgsConstructor
@Slf4j
@Profile("web")
@ResponseAnnotation
@ConditionalOnProperty(name = "factory.type", havingValue = "powder")
public class CarrierController {
    private final CarrierService carrierService;

    @Operation(summary = "Carrier", description = "Carrier 조회")
    @GetMapping("")
    public ResponseEntity<Page<Carrier>> getProductionOrder(
            CarrierSearchCondition condition,
            @org.springdoc.core.annotations.ParameterObject
            Pageable pageable
    ) {
        Page<Carrier> reuslt = carrierService.findCarrierByCondition(condition,pageable);
        return ResponseEntity.ok(reuslt);
    }

    @Operation(summary = "Carrier-Lot", description = "Carrier Lot 종합 조회")
    @GetMapping("/with-lot")
    public ResponseEntity<Page<CarrierLotSearchResultDto>> getProductionOrder(
            CarrierLotSearchCondition condition,
            @org.springdoc.core.annotations.ParameterObject
            Pageable pageable
    ) {
        Page<CarrierLotSearchResultDto> reuslt = carrierService.findCarrierLotByCondition(condition,pageable);
        return ResponseEntity.ok(reuslt);
    }

    @Operation(summary = "Carrier 단건 조회", description = "ID 기준 Carrier 단건 상세 조회")
    @GetMapping("/{id}")
    public ResponseEntity<?> getCarrier(@PathVariable("id") String id) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Carrier result = carrierService.findById(longId);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(result), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Carrier 등록", description = "신규 Carrier 등록 및 CARRIER_HISTORY 이력 적재")
    @PostMapping("")
    public ResponseEntity<Page<Carrier>> createCarrier(@RequestBody CarrierCreateRequestDto dto) {
        Carrier created = carrierService.createCarrier(dto);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(created), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Carrier 수정", description = "ID 기준 Carrier 정보 수정 및 CARRIER_HISTORY 이력 적재")
    @PutMapping("/{id}")
    public ResponseEntity<?> updateCarrier(
            @PathVariable("id") String id,
            @RequestBody CarrierUpdateRequestDto dto
    ) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Carrier updated = carrierService.updateCarrier(longId, dto);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(updated), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Carrier 단건 삭제", description = "ID 기준 Carrier 단건 삭제 및 CARRIER_HISTORY 삭제 이력 적재")
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteCarrier(
            @PathVariable("id") String id,
            @RequestParam(value = "eventUser", required = false, defaultValue = "SYSTEM") String eventUser,
            @RequestParam(value = "eventComment", required = false, defaultValue = "Carrier deleted") String eventComment
    ) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        carrierService.deleteCarrier(longId, eventUser, eventComment);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Carrier 복수 삭제", description = "선택된 ID 목록 일괄 삭제 및 CARRIER_HISTORY 삭제 이력 적재")
    @DeleteMapping("/batch-delete")
    public ResponseEntity<String> deleteCarriers(@RequestBody CarrierDeleteRequestDto dto) {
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
        carrierService.deleteCarriers(longIds, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Carrier Scrap", description = "Carrier 폐기(Scrap) 처리")
    @PostMapping("/scrap")
    public ResponseEntity<String> scrapCarrier(@RequestBody CarrierScrapRequestDto dto) {
        if (dto == null || dto.getId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longId;
        try {
            longId = Long.parseLong(dto.getId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        carrierService.scrapCarrier(longId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Carrier UnScrap", description = "Carrier 폐기 취소(UnScrap) 처리")
    @PostMapping("/unscrap")
    public ResponseEntity<String> unScrapCarrier(@RequestBody CarrierUnScrapRequestDto dto) {
        if (dto == null || dto.getId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longId;
        try {
            longId = Long.parseLong(dto.getId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        carrierService.unScrapCarrier(longId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Carrier Hold", description = "Carrier 보류(Hold) 처리")
    @PostMapping("/hold")
    public ResponseEntity<String> holdCarrier(@RequestBody CarrierHoldRequestDto dto) {
        if (dto == null || dto.getId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longId;
        try {
            longId = Long.parseLong(dto.getId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        carrierService.holdCarrier(longId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Carrier Release", description = "Carrier 보류 해제(Release) 처리")
    @PostMapping("/release")
    public ResponseEntity<String> releaseCarrier(@RequestBody CarrierReleaseRequestDto dto) {
        if (dto == null || dto.getId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longId;
        try {
            longId = Long.parseLong(dto.getId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        carrierService.releaseCarrier(longId, dto);
        return ResponseEntity.ok("SUCCESS");
    }


}
