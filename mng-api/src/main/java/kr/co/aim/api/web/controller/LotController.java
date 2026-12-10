package kr.co.aim.api.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.co.aim.api.dto.LotCreateRequestDto;
import kr.co.aim.api.dto.LotUpdateRequestDto;
import kr.co.aim.api.service.LotService;
import kr.co.aim.common.annotation.ResponseAnnotation;
import kr.co.aim.domain.repository.condition.LotSearchCondition;
import kr.co.aim.domain.repository.dto.LotDeleteRequestDto;
import kr.co.aim.domain.model.Lot;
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

@Tag(name = "MNG Lot Carrier Mapping", description = "기준정보 Lot Carrier Mapping 관리 API")
@RestController
@RequestMapping("/api/v1/mng/lot")
@RequiredArgsConstructor
@Profile("web")
@ResponseAnnotation
@ConditionalOnProperty(name = "factory.type", havingValue = "powder")
public class LotController {

    private final LotService lotService;

    @Operation(summary = "Lot Carrier Mapping 목록 조회")
    @GetMapping("")
    public ResponseEntity<Page<Lot>> getLots(
            LotSearchCondition condition,
            @ParameterObject Pageable pageable
    ) {
        Page<Lot> result = lotService.findLotWithConditions(condition, pageable);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "Lot Carrier Mapping 상세 조회")
    @GetMapping("/{id}")
    public ResponseEntity<?> getLot(@PathVariable("id") String id) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Lot result = lotService.findById(longId);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(result), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Lot Carrier Mapping 등록")
    @PostMapping("")
    public ResponseEntity<Page<Lot>> createLot(@RequestBody LotCreateRequestDto dto) {
        Lot created = lotService.createLot(dto);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(created), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Lot Carrier Mapping 수정")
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

    @Operation(summary = "Lot Carrier Mapping 단건 삭제")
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

    @Operation(summary = "Lot Carrier Mapping 복수 삭제")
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
}