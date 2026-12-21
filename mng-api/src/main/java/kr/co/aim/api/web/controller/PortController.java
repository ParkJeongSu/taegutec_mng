package kr.co.aim.api.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.co.aim.api.service.PortService;
import kr.co.aim.common.annotation.ResponseAnnotation;
import kr.co.aim.domain.model.Port;
import kr.co.aim.domain.repository.condition.PortSearchCondition;
import kr.co.aim.domain.repository.dto.PortDeleteRequestDto;
import kr.co.aim.domain.repository.dto.PortSaveRequestDto;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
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

@Tag(name = "MNG Port", description = "Port 관리 API")
@RestController
@RequestMapping("/api/v1/mng/port")
@RequiredArgsConstructor
@Profile("web")
@ResponseAnnotation
public class PortController {

    private final PortService portService;

    @Operation(summary = "Port 목록 조회", description = "동적 조건 및 페이징 기반 Port 목록 조회")
    @GetMapping("")
    public ResponseEntity<Page<Port>> getPorts(
            PortSearchCondition condition,
            @ParameterObject Pageable pageable
    ) {
        Page<Port> result = portService.findPortWithConditions(condition, pageable);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "Port 상세 조회", description = "ID 기준 Port 단건 상세 조회")
    @GetMapping("/{id}")
    public ResponseEntity<?> getPort(@PathVariable("id") String id) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Port result = portService.findById(longId);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(result), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Port 생성", description = "신규 Port 생성 및 PORT_HISTORY 이력 적재")
    @PostMapping("")
    public ResponseEntity<Page<Port>> createPort(@RequestBody PortSaveRequestDto dto) {
        Port created = portService.createPort(dto);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(created), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Port 수정", description = "ID 기준 Port 정보 수정 및 PORT_HISTORY 이력 적재")
    @PutMapping("/{id}")
    public ResponseEntity<?> updatePort(
            @PathVariable("id") String id,
            @RequestBody PortSaveRequestDto dto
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
        Port modified = portService.updatePort(dto);
        return ResponseEntity.ok(new PageImpl<>(Collections.singletonList(modified), PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "Port 단건 삭제", description = "ID 기준 Port 단건 삭제 및 PORT_HISTORY 삭제 이력 적재")
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deletePort(
            @PathVariable("id") String id,
            @RequestParam(value = "eventUser", required = false, defaultValue = "SYSTEM") String eventUser,
            @RequestParam(value = "eventComment", required = false, defaultValue = "Port deleted") String eventComment
    ) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        portService.deletePort(longId, eventUser, eventComment);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "Port 복수 삭제", description = "선택된 ID 목록 일괄 삭제 및 PORT_HISTORY 삭제 이력 적재")
    @DeleteMapping("/batch-delete")
    public ResponseEntity<String> deletePorts(@RequestBody PortDeleteRequestDto dto) {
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
        portService.deletePorts(longIds, dto);
        return ResponseEntity.ok("SUCCESS");
    }
}
