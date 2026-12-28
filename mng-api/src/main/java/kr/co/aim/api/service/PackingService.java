package kr.co.aim.api.service;

import kr.co.aim.api.dto.powder.PackingEndRequestDto;
import kr.co.aim.api.dto.powder.PackingStartRequestDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PackingService {

    @Transactional(value = "mssqlTransactionManager")
    public void packingStart(Long productionOrderId, PackingStartRequestDto dto) {
        // TODO: 비즈니스 로직 구현
    }

    @Transactional(value = "mssqlTransactionManager")
    public void packingEnd(Long productionOrderId, PackingEndRequestDto dto) {
        // TODO: 비즈니스 로직 구현
    }
}
