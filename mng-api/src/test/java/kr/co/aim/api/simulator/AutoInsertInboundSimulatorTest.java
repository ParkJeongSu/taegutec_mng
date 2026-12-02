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
@Transactional("db2TransactionManager") // 테스트 종료 후 db2(또는 임시 mssql) INSERT 데이터 자동 롤백
@Rollback(false) // 추가: 테스트 종료 시 롤백하지 않고 DB에 실제 커밋
@Disabled("로컬 DB 수동 검증용")
class AutoInsertInboundSimulatorTest {

    @Autowired
    private AutoInsertInboundSimulator autoInsertInboundSimulator;

    @Autowired
    private IdocJpaRepository idocJpaRepository;

    @Autowired
    private H2OrderMJpaRepository h2OrderMJpaRepository;

    @Autowired
    private H2OrderDJpaRepository h2OrderDJpaRepository;

    @Test
    @DisplayName("createInbound 호출 시 시퀀스(H2ORDERID, H2ORDERM_L, H2ORDERD_L)를 통해 IDOC, H2ORDERM, H2ORDERD가 정상 저장된다")
    void testCreateInboundWithSequences() {
        // Given
        InsertAutoTest testInput = InsertAutoTest.builder()
                .id(1L)
                .wareHouseName("WHS_TEST")
                .workStationId("WS_TEST_01")
                .carrierName("CARRIER_TEST_01")
                .zoneName("ZONE_A")
                .inboundPortName("PORT_IN_01")
                .travelProfile("FAST")
                .state("READY")
                .build();

        // When
        autoInsertInboundSimulator.createInbound(testInput, null, null);

        // Then
        // 1. 방금 생성된 H2OrderM 조회 (carrierId 또는 cLocId 기준으로 검증)
        List<H2OrderDEntity> savedDetails = h2OrderDJpaRepository.findAll();
        H2OrderDEntity targetDetail = null;
        for (int i = savedDetails.size() - 1; i >= 0; i--) {
            H2OrderDEntity detail = savedDetails.get(i);
            if ("CARRIER_TEST_01".equals(detail.getCCoId())) {
                targetDetail = detail;
                break;
            }
        }

        assertNotNull(targetDetail, "H2ORDERD 테이블에 데이터가 저장되어야 합니다.");
        assertNotNull(targetDetail.getLineId(), "H2ORDERD_L 시퀀스로 lineId가 발급되어야 합니다.");
        assertNotNull(targetDetail.getIdocId(), "idocId가 매핑되어야 합니다.");
        assertNotNull(targetDetail.getCOrderId(), "H2ORDERID 시퀀스로 cOrderId가 발급되어야 합니다.");

        String generatedOrderId = targetDetail.getCOrderId();
        Long generatedIdocId = targetDetail.getIdocId();

        // 2. H2OrderM 검증
        List<H2OrderMEntity> savedMasters = h2OrderMJpaRepository.findByCOrderId(generatedOrderId);
        assertFalse(savedMasters.isEmpty(), "H2ORDERM 테이블에 동일한 cOrderId로 데이터가 저장되어야 합니다.");
        H2OrderMEntity targetMaster = savedMasters.get(0);
        assertNotNull(targetMaster.getLineId(), "H2ORDERM_L 시퀀스로 lineId가 발급되어야 합니다.");
        assertEquals(generatedIdocId, targetMaster.getIdocId());
        assertEquals("PORT_IN_01", targetMaster.getCLocId());
        assertEquals("WS_TEST_01", targetMaster.getCWcId());

        // 3. IDOC 검증
        Optional<IdocEntity> savedIdocOpt = idocJpaRepository.findByLineId(generatedIdocId);
        assertTrue(savedIdocOpt.isPresent(), "IDOC 테이블에 해당 lineId로 데이터가 저장되어야 합니다.");

        System.out.println("=== [createInbound 시퀀스 발급 검증 결과] ===");
        System.out.println("발급된 IDOC lineId    : " + generatedIdocId);
        System.out.println("발급된 H2ORDERID      : " + generatedOrderId);
        System.out.println("발급된 H2ORDERM lineId: " + targetMaster.getLineId());
        System.out.println("발급된 H2ORDERD lineId: " + targetDetail.getLineId());
    }
}