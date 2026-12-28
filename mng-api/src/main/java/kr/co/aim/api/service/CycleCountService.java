package kr.co.aim.api.service;

import kr.co.aim.api.dto.powder.CycleCountAdjustRequestDto;
import kr.co.aim.api.dto.powder.CycleCountEndRequestDto;
import kr.co.aim.api.dto.powder.CycleCountStartRequestDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CycleCountService {

    @Transactional(value = "mssqlTransactionManager")
    public void startCycleCount(Long productionOrderId, CycleCountStartRequestDto dto) {
        // TODO: 비즈니스 로직 구현
    }

    @Transactional(value = "mssqlTransactionManager")
    public void endCycleCount(Long productionOrderId, CycleCountEndRequestDto dto) {
        // TODO: 비즈니스 로직 구현
    }

    @Transactional(value = "mssqlTransactionManager")
    public void adjustCycleCount(Long productionOrderId, CycleCountAdjustRequestDto dto) {
        // TODO: 비즈니스 로직 구현
    }
}
