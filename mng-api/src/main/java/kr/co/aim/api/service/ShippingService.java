package kr.co.aim.api.service;

import kr.co.aim.api.dto.powder.ShippingRequestDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ShippingService {

    @Transactional(value = "mssqlTransactionManager")
    public void ship(Long productionOrderId, ShippingRequestDto dto) {
        // TODO: 비즈니스 로직 구현
    }
}
