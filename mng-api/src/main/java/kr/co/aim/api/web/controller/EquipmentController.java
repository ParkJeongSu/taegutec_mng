package kr.co.aim.api.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.co.aim.api.dto.EquipmentCreateRequestDto;
import kr.co.aim.api.dto.EquipmentUpdateRequestDto;
import kr.co.aim.api.service.EquipmentService;
import kr.co.aim.common.annotation.ResponseAnnotation;
import kr.co.aim.domain.repository.condition.EquipmentSearchCondition;
import kr.co.aim.domain.repository.dto.EquipmentDeleteRequestDto;
import kr.co.aim.domain.model.Equipment;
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

@Tag(name = "MNG Equipment", description = "MNG Equipmnent 관련 API")
@RestController
@RequestMapping("/api/v1/mng/equipment")
@RequiredArgsConstructor
@Slf4j
@ResponseAnnotation
@Profile("web")
@ConditionalOnProperty(name = "factory.type", havingValue = "powder")
public class EquipmentController {
    private final EquipmentService equipmentService;

    @Operation(summary = "Equipment", description = "Equipment 조회")
    @GetMapping("")
    public ResponseEntity<Page<Equipment>> getEquipmentList(
            EquipmentSearchCondition condition,
            @org.springdoc.core.annotations.ParameterObject
            Pageable pageable
    ) {
        Page<Equipment> reuslt = equipmentService.findEquipmentByCondition(condition, pageable);
        return ResponseEntity.ok(reuslt);
    }

    @Operation(summary = "Equipment 단건 조회", description = "ID 기준 Equipment 단건 상세 조회")
    @GetMapping("/{id}")
    public ResponseEntity<?> getEquipment(@PathVariable("id") String id) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Equipment result = equipmentService.findById(longId);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(result), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Equipment 등록", description = "신규 Equipment 등록 및 EQUIPMENT_HISTORY 이력 적재")
    @PostMapping("")
    public ResponseEntity<Page<Equipment>> createEquipment(@RequestBody EquipmentCreateRequestDto dto) {
        Equipment created = equipmentService.createEquipment(dto);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(created), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Equipment 수정", description = "ID 기준 Equipment 정보 수정 및 EQUIPMENT_HISTORY 이력 적재")
    @PutMapping("/{id}")
    public ResponseEntity<?> updateEquipment(
            @PathVariable("id") String id,
            @RequestBody EquipmentUpdateRequestDto dto
    ) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Equipment updated = equipmentService.updateEquipment(longId, dto);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(updated), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Equipment 단건 삭제", description = "ID 기준 Equipment 단건 삭제 및 EQUIPMENT_HISTORY 삭제 이력 적재")
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteEquipment(
            @PathVariable("id") String id,
            @RequestParam(value = "eventUser", required = false, defaultValue = "SYSTEM") String eventUser,
            @RequestParam(value = "eventComment", required = false, defaultValue = "Equipment deleted") String eventComment
    ) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        equipmentService.deleteEquipment(longId, eventUser, eventComment);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Equipment 복수 삭제", description = "선택된 ID 목록 일괄 삭제 및 EQUIPMENT_HISTORY 삭제 이력 적재")
    @DeleteMapping("/batch-delete")
    public ResponseEntity<String> deleteEquipments(@RequestBody EquipmentDeleteRequestDto dto) {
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
        equipmentService.deleteEquipments(longIds, dto);
        return ResponseEntity.ok("SUCCESS");
    }

}
