package kr.co.aim.api.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.co.aim.api.dto.powder.ShippingRequestDto;
import kr.co.aim.api.service.ShippingService;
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

@Tag(name = "MNG 제품 출하 관리", description = "MNG 제품 출하(Shipping) 관련 API")
@RestController
@RequestMapping("/api/v1/mng/shipping")
@RequiredArgsConstructor
@Slf4j
@ResponseAnnotation
@Profile("web")
@ConditionalOnProperty(name = "factory.type", havingValue = "powder")
public class ShippingController {

    private final ShippingService shippingService;

    @Operation(summary = "Product Ship", description = "제품 출하 처리")
    @PostMapping("/ship")
    public ResponseEntity<String> ship(@RequestBody ShippingRequestDto dto) {
        if (dto == null || dto.getProductionOrderId() == null) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        Long longProductionOrderId;
        try {
            longProductionOrderId = Long.parseLong(dto.getProductionOrderId().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("INVALID_ID_FORMAT");
        }
        shippingService.ship(longProductionOrderId, dto);
        return ResponseEntity.ok("SUCCESS");
    }
}
