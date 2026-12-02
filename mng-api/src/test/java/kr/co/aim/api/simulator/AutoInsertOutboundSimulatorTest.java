package kr.co.aim.api.simulator;

import kr.co.aim.domain.model.InsertAutoTest;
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
class AutoInsertOutboundSimulatorTest {

    @Autowired
    private AutoInsertOutboundSimulator autoInsertOutboundSimulator;

    @Autowired
    private IdocJpaRepository idocJpaRepository;

    @Autowired
    private H2OrderMJpaRepository h2OrderMJpaRepository;

    @Autowired
    private H2OrderDJpaRepository h2OrderDJpaRepository;

    @Test
    @DisplayName("createOutbound 호출 시 시퀀스를 통해 IDOC(5억대역), H2ORDERM, H2ORDERD가 정상 저장된다")
    void testCreateOutboundWithSequences() {
        // Given
        InsertAutoTest testInput = InsertAutoTest.builder()
                .id(1L)
                .wareHouseName("WHS_TEST")
                .workStationId("WS_OUT_01")
                .carrierName("CARRIER_OUT_01")
                .zoneName("ZONE_A")
                .inboundPortName("PORT_OUT_01")
                .travelProfile("FAST")
                .state("READY")
                .build();

        // When
        autoInsertOutboundSimulator.createOutbound(testInput, null, null);

        // Then
        List<H2OrderDEntity> savedDetails = h2OrderDJpaRepository.findAll();
        H2OrderDEntity targetDetail = null;
        for (int i = savedDetails.size() - 1; i >= 0; i--) {
            H2OrderDEntity detail = savedDetails.get(i);
            if ("CARRIER_OUT_01".equals(detail.getCCoId())) {
                targetDetail = detail;
                break;
            }
        }

        assertNotNull(targetDetail, "H2ORDERD 테이블에 데이터가 저장되어야 합니다.");
        assertNotNull(targetDetail.getLineId());
        assertEquals("40", targetDetail.getDataCode());

        String generatedOrderId = targetDetail.getCOrderId();
        Long generatedIdocId = targetDetail.getIdocId();

        assertTrue(generatedIdocId >= 500000000L && generatedIdocId <= 999999999L,
                "IDOC_GAL 시퀀스를 통해 500,000,000 이상 대역으로 발급되어야 합니다.");

        List<H2OrderMEntity> savedMasters = h2OrderMJpaRepository.findByCOrderId(generatedOrderId);
        assertFalse(savedMasters.isEmpty(), "H2ORDERM 테이블에 데이터가 저장되어야 합니다.");
        H2OrderMEntity targetMaster = savedMasters.get(0);
        assertEquals(generatedIdocId, targetMaster.getIdocId());
        assertEquals("PORT_OUT_01", targetMaster.getCLocId());

        Optional<IdocEntity> savedIdocOpt = idocJpaRepository.findByLineId(generatedIdocId);
        assertTrue(savedIdocOpt.isPresent(), "IDOC 테이블에 데이터가 저장되어야 합니다.");

        System.out.println("=== [createOutbound 시퀀스 발급 검증 결과] ===");
        System.out.println("발급된 IDOC lineId    : " + generatedIdocId);
        System.out.println("발급된 H2ORDERID      : " + generatedOrderId);
        System.out.println("발급된 H2ORDERM lineId: " + targetMaster.getLineId());
        System.out.println("발급된 H2ORDERD lineId: " + targetDetail.getLineId());
    }
}