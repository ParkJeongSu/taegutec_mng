package kr.co.aim.api.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.co.aim.api.dto.ItemResponse;
import kr.co.aim.api.service.ItemService;
import kr.co.aim.common.annotation.ResponseAnnotation;
import kr.co.aim.domain.repository.condition.ItemSearchCondition;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "MNG Item", description = "통합 품목(ProductDef + MaterialDef) 조회 API")
@RestController
@RequestMapping("/api/v1/mng/item")
@RequiredArgsConstructor
@Profile("web")
@ResponseAnnotation
@ConditionalOnProperty(name = "factory.type", havingValue = "powder")
public class ItemController {

    private final ItemService itemService;

    @Operation(summary = "통합 품목(Item) 전체 목록 조회", description = "ProductDef와 MaterialDef를 통합하여 콤보박스용 Item 목록을 반환합니다.")
    @GetMapping("")
    public ResponseEntity<Page<ItemResponse>> getItems(
            ItemSearchCondition condition,
            @ParameterObject Pageable pageable
    ) {
        Page<ItemResponse> result = itemService.findAllItems(condition, pageable);
        return ResponseEntity.ok(result);
    }
}
