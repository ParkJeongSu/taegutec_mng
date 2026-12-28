package kr.co.aim.api.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.co.aim.api.dto.LotAssignCarrierRequestDto;
import kr.co.aim.api.dto.LotCreateRequestDto;
import kr.co.aim.api.dto.LotDeassignCarrierRequestDto;
import kr.co.aim.api.dto.LotHoldRequestDto;
import kr.co.aim.api.dto.LotReleaseRequestDto;
import kr.co.aim.api.dto.LotShipCancelRequestDto;
import kr.co.aim.api.dto.LotShipRequestDto;
import kr.co.aim.api.dto.LotUpdateRequestDto;
import kr.co.aim.api.service.LotService;
import kr.co.aim.common.annotation.ResponseAnnotation;
import kr.co.aim.domain.repository.condition.LotHistorySearchCondition;
import kr.co.aim.domain.repository.condition.LotSearchCondition;
import kr.co.aim.domain.repository.dto.LotDeleteRequestDto;
import kr.co.aim.domain.repository.dto.powder.LotResponse;
import kr.co.aim.domain.model.Carrier;
import kr.co.aim.domain.model.Lot;
import kr.co.aim.domain.model.LotHistory;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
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

@Tag(name = "MNG Lot", description = "기준정보 Lot 관리 API")
@RestController
@RequestMapping("/api/v1/mng/lot")
@RequiredArgsConstructor
@Profile("web")
@ResponseAnnotation
@ConditionalOnProperty(name = "factory.type", havingValue = "powder")
public class LotController {

    private final LotService lotService;

    @Operation(summary = "Lot 목록 조회", description = "Lot의 carrierName 기준으로 Carrier 정보가 LEFT JOIN된 통합 목록을 조회합니다.")
    @GetMapping("")
    public ResponseEntity<Page<LotResponse>> getLots(
            LotSearchCondition condition,
            @ParameterObject Pageable pageable
    ) {
        Page<LotResponse> result = lotService.findLotWithConditions(condition, pageable);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "Lot 연결 Carrier 중복 제거 목록 조회", description = "Lot 검색 조건에 해당하는 Lot과 연결된 Carrier 목록을 중복 제거(DISTINCT)하여 조회합니다.")
    @GetMapping("/carriers")
    public ResponseEntity<Page<Carrier>> getDistinctCarriers(
            LotSearchCondition condition,
            @ParameterObject Pageable pageable
    ) {
        Page<Carrier> result = lotService.findDistinctCarriersByLotConditions(condition, pageable);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "Lot 이력 목록 조회", description = "동적 조건 및 페이징 기반 LotHistory 이력 목록을 조회합니다.")
    @GetMapping("/history")
    public ResponseEntity<Page<LotHistory>> getLotHistory(
            LotHistorySearchCondition condition,
            @ParameterObject Pageable pageable
    ) {
        Page<LotHistory> result = lotService.findLotHistoryWithConditions(condition, pageable);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "Lot 상세 조회", description = "Lot의 carrierName 기준으로 Carrier 정보가 LEFT JOIN된 단건 상세 정보를 조회합니다.")
    @GetMapping("/{id}")
    public ResponseEntity<?> getLot(@PathVariable("id") String id) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        LotResponse result = lotService.findLotResponseById(longId);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(result), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Lot 등록")
    @PostMapping("")
    public ResponseEntity<Page<Lot>> createLot(@RequestBody LotCreateRequestDto dto) {
        Lot created = lotService.createLot(dto);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(created), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Lot 수정")
    @PutMapping("/{id}")
    public ResponseEntity<?> updateLot(
            @PathVariable("id") String id,
            @RequestBody LotUpdateRequestDto dto
    ) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Lot updated = lotService.updateLot(longId, dto);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(updated), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Lot 단건 삭제")
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteLot(
            @PathVariable("id") String id,
            @RequestParam(value = "eventUser", required = false, defaultValue = "SYSTEM") String eventUser,
            @RequestParam(value = "eventComment", required = false, defaultValue = "Lot deleted") String eventComment
    ) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        lotService.deleteLot(longId, eventUser, eventComment);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Lot 복수 삭제")
    @DeleteMapping("/batch-delete")
    public ResponseEntity<String> deleteLots(@RequestBody LotDeleteRequestDto dto) {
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
        lotService.deleteLots(longIds, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Lot Assign Carrier", description = "Lot에 캐리어(Carrier) 할당")
    @PostMapping("/assign-carrier")
    public ResponseEntity<String> assignCarrier(@RequestBody LotAssignCarrierRequestDto dto) {
        if (dto == null || dto.getId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longId;
        try {
            longId = Long.parseLong(dto.getId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        lotService.assignCarrier(longId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Lot Deassign Carrier", description = "Lot에서 캐리어(Carrier) 할당 해제")
    @PostMapping("/deassign-carrier")
    public ResponseEntity<String> deassignCarrier(@RequestBody LotDeassignCarrierRequestDto dto) {
        if (dto == null || dto.getId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longId;
        try {
            longId = Long.parseLong(dto.getId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        lotService.deassignCarrier(longId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Lot Hold", description = "Lot 보류(Hold) 처리")
    @PostMapping("/hold")
    public ResponseEntity<String> holdLot(@RequestBody LotHoldRequestDto dto) {
        if (dto == null || dto.getId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longId;
        try {
            longId = Long.parseLong(dto.getId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        lotService.holdLot(longId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Lot Release", description = "Lot 보류 해제(Release) 처리")
    @PostMapping("/release")
    public ResponseEntity<String> releaseLot(@RequestBody LotReleaseRequestDto dto) {
        if (dto == null || dto.getId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longId;
        try {
            longId = Long.parseLong(dto.getId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        lotService.releaseLot(longId, dto);
        return ResponseEntity.ok("SUCCESS");
    }

//    @Operation(summary = "Lot Ship", description = "Lot 목록 일괄 출하 처리")
//    @PostMapping("/ship")
//    public ResponseEntity<String> shipLots(@RequestBody LotShipRequestDto dto) {
//        if (dto == null || dto.getLotNames() == null || dto.getLotNames().isEmpty()) {
//            return ResponseEntity.badRequest().body("INVALID_LOT_NAMES");
//        }
//        lotService.shipLots(dto);
//        return ResponseEntity.ok("SUCCESS");
//    }
//
//    @Operation(summary = "Lot Ship Cancel", description = "Lot 목록 일괄 출하 취소 처리")
//    @PostMapping("/ship-cancel")
//    public ResponseEntity<String> cancelShipLots(@RequestBody LotShipCancelRequestDto dto) {
//        if (dto == null || dto.getLotNames() == null || dto.getLotNames().isEmpty()) {
//            return ResponseEntity.badRequest().body("INVALID_LOT_NAMES");
//        }
//        lotService.cancelShipLots(dto);
//        return ResponseEntity.ok("SUCCESS");
//    }


}