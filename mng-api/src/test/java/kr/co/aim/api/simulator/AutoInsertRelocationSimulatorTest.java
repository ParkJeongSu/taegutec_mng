package kr.co.aim.api.simulator;

import kr.co.aim.domain.model.InsertAutoRelocationTest;
import kr.co.aim.infra.persistence.db2entity.insert.H2OrderDEntity;
import kr.co.aim.infra.persistence.db2entity.insert.H2OrderMEntity;
import kr.co.aim.infra.persistence.db2entity.insert.IdocEntity;
import kr.co.aim.infra.persistence.db2springdatajpa.insert.H2OrderDJpaRepository;
import kr.co.aim.infra.persistence.db2springdatajpa.insert.H2OrderMJpaRepository;
import kr.co.aim.infra.persistence.db2springdatajpa.insert.IdocJpaRepository;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.Rollback;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        properties = {
                "factory.type=insert",
                "spring.profiles.active=scheduler"
        }
)
@Transactional("db2TransactionManager")
@Rollback(false) // DB 커밋 후 데이터 확인용 (자동 롤백을 원하면 true로 변경)
@Disabled("로컬 DB 수동 검증용")
class AutoInsertRelocationSimulatorTest {

    @Autowired
    private AutoInsertRelocationSimulator autoInsertRelocationSimulator;

    @Autowired
    private IdocJpaRepository idocJpaRepository;

    @Autowired
    private H2OrderMJpaRepository h2OrderMJpaRepository;

    @Autowired
    private H2OrderDJpaRepository h2OrderDJpaRepository;

    @Test
    @DisplayName("1. createRelocation1 호출 시 ZONE_1 -> ZONE_2 이동 오더(IDOC 1건, H2ORDERM 1건, H2ORDERD 2건)가 저장된다")
    void testCreateRelocation1WithSequences() {
        // Given
        InsertAutoRelocationTest testInput = InsertAutoRelocationTest.builder()
                .id(1L)
                .wareHouseName1("WHS_1")
                .wareHouseName2("WHS_2")
                .zoneName1("ZONE_1")
                .zoneName2("ZONE_2")
                .carrierName("CARRIER_REL_01")
                .state("READY")
                .build();

        // When
        autoInsertRelocationSimulator.createRelocation1(testInput, null, null);

        // Then
        verifyRelocationOrder("CARRIER_REL_01", "ZONE_1", "ZONE_2", "createRelocation1");
    }

    @Test
    @DisplayName("2. createRelocation2 호출 시 ZONE_2 -> ZONE_1 복귀 오더(IDOC 1건, H2ORDERM 1건, H2ORDERD 2건)가 저장된다")
    void testCreateRelocation2WithSequences() {
        // Given
        InsertAutoRelocationTest testInput = InsertAutoRelocationTest.builder()
                .id(2L)
                .wareHouseName1("WHS_1")
                .wareHouseName2("WHS_2")
                .zoneName1("ZONE_1")
                .zoneName2("ZONE_2")
                .carrierName("CARRIER_REL_02")
                .state("READY")
                .build();

        // When
        autoInsertRelocationSimulator.createRelocation2(testInput, null, null);

        // Then
        verifyRelocationOrder("CARRIER_REL_02", "ZONE_2", "ZONE_1", "createRelocation2");
    }

    private void verifyRelocationOrder(String carrierName, String expectedSourceZone, String expectedTargetZone, String label) {
        List<H2OrderDEntity> allDetails = h2OrderDJpaRepository.findAll();
        String generatedOrderId = null;

        for (int i = allDetails.size() - 1; i >= 0; i--) {
            H2OrderDEntity detail = allDetails.get(i);
            if (carrierName.equals(detail.getCCoId())) {
                generatedOrderId = detail.getCOrderId();
                break;
            }
        }

        assertNotNull(generatedOrderId, "H2ORDERD 테이블에 생성된 cOrderId가 존재해야 합니다.");

        List<H2OrderDEntity> orderDetails = h2OrderDJpaRepository.findByCOrderId(generatedOrderId);
        assertEquals(2, orderDetails.size(), "Relocation 오더는 Source/Target 2건의 H2ORDERD가 저장되어야 합니다.");

        H2OrderDEntity sourceDetail = orderDetails.get(0);
        H2OrderDEntity targetDetail = orderDetails.get(1);

        assertEquals(expectedSourceZone, sourceDetail.getCZone());
        assertEquals(expectedTargetZone, targetDetail.getCZone());

        Long generatedIdocId = sourceDetail.getIdocId();
        assertTrue(generatedIdocId >= 500000000L && generatedIdocId <= 999999999L);

        List<H2OrderMEntity> savedMasters = h2OrderMJpaRepository.findByCOrderId(generatedOrderId);
        assertEquals(1, savedMasters.size());
        H2OrderMEntity targetMaster = savedMasters.get(0);

        Optional<IdocEntity> savedIdocOpt = idocJpaRepository.findByLineId(generatedIdocId);
        assertTrue(savedIdocOpt.isPresent());

        System.out.println("=== [" + label + " 시퀀스 발급 검증 결과] ===");
        System.out.println("발급된 IDOC lineId           : " + generatedIdocId);
        System.out.println("발급된 H2ORDERID             : " + generatedOrderId);
        System.out.println("발급된 H2ORDERM lineId       : " + targetMaster.getLineId());
        System.out.println("발급된 H2ORDERD Source lineId: " + sourceDetail.getLineId() + " (" + sourceDetail.getCZone() + ")");
        System.out.println("발급된 H2ORDERD Target lineId: " + targetDetail.getLineId() + " (" + targetDetail.getCZone() + ")");
    }
}