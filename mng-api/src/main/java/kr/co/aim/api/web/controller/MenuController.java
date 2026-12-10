package kr.co.aim.api.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.co.aim.domain.repository.dto.MenuDeleteRequestDto;
import kr.co.aim.api.dto.MenuCreateRequestDto;
import kr.co.aim.api.dto.MenuResponse;
import kr.co.aim.api.dto.MenuUpdateRequestDto;
import kr.co.aim.api.dto.UserAuthorizedMenuResponse;
import kr.co.aim.api.dto.UserGroupMenuAuthResponse;
import kr.co.aim.api.service.MenuService;
import kr.co.aim.common.annotation.ResponseAnnotation;
import kr.co.aim.domain.repository.condition.MenuSearchCondition;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@Tag(name = "MNG Menu", description = "기준정보 메뉴(MENU) 관리 API")
@RestController
@RequestMapping("/api/v1/mng/menu")
@RequiredArgsConstructor
@Slf4j
@Profile("web")
@ResponseAnnotation
public class MenuController {

    private final MenuService menuService;

    @Operation(summary = "메뉴 목록 조회", description = "동적 조건 및 페이징 메뉴 목록 Page 반환")
    @GetMapping("")
    public ResponseEntity<Page<MenuResponse>> getMenus(
            MenuSearchCondition condition,
            @ParameterObject Pageable pageable
    ) {
        Page<MenuResponse> result = menuService.findMenus(condition, pageable);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "공장별 메뉴 계층 트리 조회", description = "공장별 메뉴 정렬 계층 목록 Page 반환")
    @GetMapping("/tree")
    public ResponseEntity<Page<MenuResponse>> getTreeMenus(
            @RequestParam(value = "factoryName", required = false) String factoryName
    ) {
        Page<MenuResponse> result = menuService.findTreeMenus(factoryName);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "특정 메뉴 상세 조회", description = "TSID(Long id) 기준 메뉴 상세 정보 Page 반환")
    @GetMapping("/{id}")
    public ResponseEntity<?> getMenu(@PathVariable("id") String id) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        MenuResponse result = menuService.findById(longId);
        List<MenuResponse> list = new ArrayList<>();
        list.add(result);
        return ResponseEntity.ok(new PageImpl<>(list, PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "신규 메뉴 등록", description = "신규 메뉴 등록 및 MENU_HISTORY 이력 적재")
    @PostMapping("")
    public ResponseEntity<Page<MenuResponse>> createMenu(@RequestBody MenuCreateRequestDto dto) {
        MenuResponse created = menuService.createMenu(dto);
        List<MenuResponse> list = new ArrayList<>();
        list.add(created);
        return ResponseEntity.ok(new PageImpl<>(list, PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "메뉴 정보 수정", description = "TSID(Long id) 기준 메뉴 정보 수정 및 동일 TSID 기준 이력 적재")
    @PutMapping("/{id}")
    public ResponseEntity<?> updateMenu(
            @PathVariable("id") String id,
            @RequestBody MenuUpdateRequestDto dto
    ) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        MenuResponse updated = menuService.updateMenu(longId, dto);
        List<MenuResponse> list = new ArrayList<>();
        list.add(updated);
        return ResponseEntity.ok(new PageImpl<>(list, PageRequest.of(0, 1), 1));
    }

    @Operation(summary = "메뉴 단건 삭제", description = "TSID(Long id) 기준 단건 삭제 및 삭제 이력 적재")
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteMenu(
            @PathVariable("id") String id,
            @RequestParam(value = "eventUser", required = false, defaultValue = "SYSTEM") String eventUser,
            @RequestParam(value = "eventComment", required = false, defaultValue = "Menu deleted") String eventComment
    ) {
        Long longId;
        try {
            longId = Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        menuService.deleteMenu(longId, eventUser, eventComment);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "메뉴 복수 벌크 삭제", description = "선택된 TSID(ID) 리스트에 대한 In-Batch 벌크 삭제 및 이력 적재")
    @DeleteMapping("/batch-delete")
    public ResponseEntity<String> deleteMenus(@RequestBody MenuDeleteRequestDto dto) {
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
        menuService.deleteMenus(longIds, dto);
        return ResponseEntity.ok("SUCCESS");
    }

    @Operation(summary = "사용자 권한 메뉴 계층 트리 조회", description = "사용자 ID(TSID) 기준 권한이 부여된 메뉴 목록을 계층 트리 구조로 반환")
    @GetMapping("/authorized/{userId}")
    public ResponseEntity<List<UserAuthorizedMenuResponse>> getAuthorizedMenuTree(
            @PathVariable("userId") String userId
    ) {
        List<UserAuthorizedMenuResponse> tree = menuService.findAuthorizedMenuTree(userId);
        return ResponseEntity.ok(tree);
    }

    @Operation(summary = "사용자 그룹별 메뉴 권한 목록 조회", description = "특정 사용자 그룹 ID(userGroupId) 기준 부여된 메뉴 권한 목록을 조회합니다.")
    @GetMapping("/auth/group/{userGroupId}")
    public ResponseEntity<?> getMenuAuthsByUserGroup(
            @PathVariable("userGroupId") String userGroupId
    ) {
        Long longUserGroupId;
        try {
            longUserGroupId = Long.parseLong(userGroupId.trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        List<UserGroupMenuAuthResponse> result = menuService.findMenuAuthsByUserGroupId(longUserGroupId);
        return ResponseEntity.ok(result);
    }
}
