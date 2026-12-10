package kr.co.aim.api.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.co.aim.api.service.EquipmentDefService;
import kr.co.aim.common.annotation.ResponseAnnotation;
import kr.co.aim.domain.repository.dto.EquipmentDefDeleteRequestDto;
import kr.co.aim.domain.repository.dto.EquipmentDefSaveRequestDto;
import kr.co.aim.domain.repository.condition.EquipmentDefSearchCondition;
import kr.co.aim.domain.model.EquipmentDef;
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

@Tag(name = "MNG Equipment Definition", description = "기준정보 Equipment Def 관리 API")
@RestController
@RequestMapping("/api/v1/mng/equipment-def")
@RequiredArgsConstructor
@Profile("web")
@ResponseAnnotation
@ConditionalOnProperty(name = "factory.type", havingValue = "powder")
public class EquipmentDefController {

    private final EquipmentDefService equipmentDefService;

    @Operation(summary = "Equipment Def 목록 조회")
    @GetMapping("")
    public ResponseEntity<Page<EquipmentDef>> getEquipmentDefs(
            EquipmentDefSearchCondition condition,
            @ParameterObject Pageable pageable
    ) {
        Page<EquipmentDef> result = equipmentDefService.findEquipmentDefWithConditions(condition, pageable);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "Equipment Def 상세 조회")
    @GetMapping("/{id}")
    public ResponseEntity<?> getEquipmentDef(@PathVariable("id") String id) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        EquipmentDef result = equipmentDefService.findById(longId);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(result), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Equipment Def 생성")
    @PostMapping("")
    public ResponseEntity<Page<EquipmentDef>> createEquipmentDef(@RequestBody EquipmentDefSaveRequestDto dto) {
        EquipmentDef created = equipmentDefService.createEquipmentDef(dto);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(created), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Equipment Def 수정")
    @PutMapping("/{id}")
    public ResponseEntity<?> updateEquipmentDef(
            @PathVariable("id") String id,
            @RequestBody EquipmentDefSaveRequestDto dto
    ) {
        try {
            Long.parseLong(id.trim());
            if (dto.getId() == null || dto.getId().trim().isEmpty()) {
                dto.setId(id.trim());
            } else {
                Long.parseLong(dto.getId().trim());
            }
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        EquipmentDef modified = equipmentDefService.updateEquipmentDef(dto);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(modified), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Equipment Def 복수 삭제")
    @DeleteMapping("/batch-delete")
    public ResponseEntity<String> deleteEquipmentDefs(@RequestBody EquipmentDefDeleteRequestDto dto) {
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
        equipmentDefService.deleteEquipmentDefs(longIds, dto);
        return ResponseEntity.ok("SUCCESS");
    }
}