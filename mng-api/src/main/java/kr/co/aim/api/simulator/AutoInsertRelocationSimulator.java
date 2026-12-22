package kr.co.aim.api.simulator;

import kr.co.aim.api.dto.InsertAutoRelocationTestUpdateRequestDto;
import kr.co.aim.api.dto.InsertAutoTestResultCreateRequestDto;
import kr.co.aim.api.service.InsertAutoRelocationTestService;
import kr.co.aim.api.service.InsertAutoTestService;
import kr.co.aim.common.enums.*;
import kr.co.aim.domain.model.InsertAutoRelocationTest;
import kr.co.aim.domain.model.WcsCarrier;
import kr.co.aim.domain.model.WcsShelf;
import kr.co.aim.domain.model.WcsTransferCommand;
import kr.co.aim.domain.repository.*;
import kr.co.aim.infra.persistence.db2entity.insert.H2OrderDEntity;
import kr.co.aim.infra.persistence.db2entity.insert.H2OrderMEntity;
import kr.co.aim.infra.persistence.db2entity.insert.IdocEntity;
import kr.co.aim.infra.persistence.db2springdatajpa.insert.H2OrderDJpaRepository;
import kr.co.aim.infra.persistence.db2springdatajpa.insert.H2OrderMJpaRepository;
import kr.co.aim.infra.persistence.db2springdatajpa.insert.IdocJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

//@Component
@EnableScheduling
@RequiredArgsConstructor
@Slf4j
@Profile({"scheduler"})
@ConditionalOnProperty(name = "factory.type", havingValue = "insert")
public class AutoInsertRelocationSimulator {

    private final InsertAutoTestRepository insertAutoTestRepository;
    private final InsertAutoTestService insertAutoTestService;
    private final InsertAutoRelocationTestService insertAutoRelocationTestService;
    private final InsertAutoRelocationTestRepository insertAutoRelocationTestRepository;
    private final WcsCarrierRepository wcsCarrierRepository;
    private final WcsShelfRepository wcsShelfRepository;
    private final WcsTransferCommandRepository wcsTransferCommandRepository;

    private final IdocJpaRepository idocJpaRepository;
    private final H2OrderMJpaRepository h2OrderMJpaRepository;
    private final H2OrderDJpaRepository h2OrderDJpaRepository;

    /**
     * 10초마다 relocation 상태가 가능하다면 relocation 명령을 시작
     */
    @Scheduled(fixedRate = 10000)
    @SchedulerLock(name = "autoInsertRelocationSimulator",
            lockAtMostFor = "PT10S",
            lockAtLeastFor = "PT0.9S")
    public void autoInsertRelocationSimulator() {
        List<InsertAutoRelocationTest> insertAutoRelocationTests = insertAutoRelocationTestRepository.findAll();

        for (InsertAutoRelocationTest insertAutoRelocationTest : insertAutoRelocationTests) {
            Optional<WcsCarrier> optionalWcsCarrier = wcsCarrierRepository.findByCarrierNameAndFactoryName(
                    insertAutoRelocationTest.getCarrierName(), "insert");
            if (optionalWcsCarrier.isEmpty()) {
                continue;
            }
            WcsCarrier wcsCarrier = optionalWcsCarrier.get();

            Optional<WcsShelf> optionalWcsShelf = wcsShelfRepository.findByFactoryNameAndStockerNameAndShelfName(
                    "insert",
                    wcsCarrier.getCurrentEquipmentName(),
                    wcsCarrier.getCurrentPositionName()
            );
            if (optionalWcsShelf.isEmpty()) {
                continue;
            }
            WcsShelf wcsShelf = optionalWcsShelf.get();

            Optional<WcsTransferCommand> optionalWcsTransferCommand = wcsTransferCommandRepository.findById(wcsCarrier.getTransferCommandName());

            if(optionalWcsTransferCommand.isEmpty()){
                continue;
            }
            WcsTransferCommand wcsTransferCommand = optionalWcsTransferCommand.get();
            if(StringUtils.equals(wcsTransferCommand.getCommandStatus(), "Complete")){

            }
            else{
                continue;
            }

            if (StringUtils.equals(insertAutoRelocationTest.getWareHouseName1(), wcsCarrier.getCurrentEquipmentName())) {
                if (StringUtils.equals(AutoTestState.RELOCATION_REQUESTED1.getValue(), insertAutoRelocationTest.getState())) {
                    continue;
                }

                InsertAutoTestResultCreateRequestDto dto = InsertAutoTestResultCreateRequestDto.builder()
                        .autoTestId(insertAutoRelocationTest.getId())
                        .state("success")
                        .result("relocation1-completed")
                        .build();
                insertAutoTestService.addTestResult(insertAutoRelocationTest.getId(), dto);

                InsertAutoRelocationTestUpdateRequestDto updateDto = InsertAutoRelocationTestUpdateRequestDto.builder()
                        .wareHouseName1(insertAutoRelocationTest.getWareHouseName1())
                        .wareHouseName2(insertAutoRelocationTest.getWareHouseName2())
                        .zoneName1(insertAutoRelocationTest.getZoneName1())
                        .zoneName2(insertAutoRelocationTest.getZoneName2())
                        .carrierName(insertAutoRelocationTest.getCarrierName())
                        .state(AutoTestState.RELOCATION_REQUESTED1.getValue())
                        .build();
                insertAutoRelocationTestService.updateAutoRelocationTest(insertAutoRelocationTest.getId(), updateDto);

                createRelocation1(insertAutoRelocationTest, wcsShelf, wcsCarrier);
                continue;
            }

            if (StringUtils.equals(insertAutoRelocationTest.getWareHouseName2(), wcsCarrier.getCurrentEquipmentName())) {
                if (StringUtils.equals(AutoTestState.RELOCATION_REQUESTED2.getValue(), insertAutoRelocationTest.getState())) {
                    continue;
                }

                InsertAutoTestResultCreateRequestDto dto = InsertAutoTestResultCreateRequestDto.builder()
                        .autoTestId(insertAutoRelocationTest.getId())
                        .state("success")
                        .result("relocation2-completed")
                        .build();
                insertAutoTestService.addTestResult(insertAutoRelocationTest.getId(), dto);

                InsertAutoRelocationTestUpdateRequestDto updateDto = InsertAutoRelocationTestUpdateRequestDto.builder()
                        .wareHouseName1(insertAutoRelocationTest.getWareHouseName1())
                        .wareHouseName2(insertAutoRelocationTest.getWareHouseName2())
                        .zoneName1(insertAutoRelocationTest.getZoneName1())
                        .zoneName2(insertAutoRelocationTest.getZoneName2())
                        .carrierName(insertAutoRelocationTest.getCarrierName())
                        .state(AutoTestState.RELOCATION_REQUESTED2.getValue())
                        .build();
                insertAutoRelocationTestService.updateAutoRelocationTest(insertAutoRelocationTest.getId(), updateDto);

                createRelocation2(insertAutoRelocationTest, wcsShelf, wcsCarrier);
            }
        }
    }

    private IdocEntity buildBaseIdocForOrderCreate(LocalDateTime now, IdocTypeId idocTypeId) {
        return IdocEntity.builder()
                .lineId(idocJpaRepository.findMaxLineIdForCreateOrder())
                .idocTypId(idocTypeId.getValue())
                .state(IdocState.INITIAL.getValue())
                .errorCode(IdocErrorCode.INIT.getValue())
                .source(IdocMachine.GAL.getValue())
                .destination(IdocMachine.MNG.getValue())
                .dtimeCre(now)
                .dtimeMod(now)
                .modCnt(0)
                .build();
    }

    @Transactional(value = "db2TransactionManager")
    public void createRelocation1(InsertAutoRelocationTest insertAutoRelocationTest, WcsShelf wcsShelf, WcsCarrier wcsCarrier) {
        createRelocationOrder(
                insertAutoRelocationTest.getCarrierName(),
                insertAutoRelocationTest.getZoneName1(),
                insertAutoRelocationTest.getZoneName2()
        );
    }

    @Transactional(value = "db2TransactionManager")
    public void createRelocation2(InsertAutoRelocationTest insertAutoRelocationTest, WcsShelf wcsShelf, WcsCarrier wcsCarrier) {
        createRelocationOrder(
                insertAutoRelocationTest.getCarrierName(),
                insertAutoRelocationTest.getZoneName2(),
                insertAutoRelocationTest.getZoneName1()
        );
    }

    private void createRelocationOrder(String carrierId, String sourceZoneName, String targetZoneName) {
        Long maxOrderId = h2OrderMJpaRepository.findMaxOrderId();
        String orderId = maxOrderId.toString();
        int number = ThreadLocalRandom.current().nextInt(1_000_000, 10_000_000);
        String galId = String.valueOf(number);
        String carrierType = "TBD";
        Integer orderPriority = 5;

        LocalDateTime now = LocalDateTime.now().withNano(0);

        IdocEntity newIdoc = buildBaseIdocForOrderCreate(now, IdocTypeId.RELOCATION);
        idocJpaRepository.save(newIdoc);

        H2OrderMEntity h2OrderMEntity = H2OrderMEntity.builder()
                .lineId(h2OrderMJpaRepository.findMaxLineId())
                .idocId(newIdoc.getLineId())
                .dtimeCre(now)
                .dtimeMod(now)
                .usrMod("SIMULATOR")
                .pgmMod("SIMULATOR")
                .modCnt(0)
                .dataCode("10")
                .bookCtrl("10")
                .cClient("001")
                .cOrderId(orderId)
                .cOrderTy(TransportOrderType.RELOCATION.getValue())
                .cOrderPrio(orderPriority)
                .cGalId(galId)
                .build();
        h2OrderMJpaRepository.save(h2OrderMEntity);

        // Source H2ORDERD: H2ORDERD_L 시퀀스 1회차 호출
        H2OrderDEntity sourceH2OrderDEntity = H2OrderDEntity.builder()
                .lineId(h2OrderDJpaRepository.findMaxLineId())
                .idocId(newIdoc.getLineId())
                .dtimeCre(now)
                .dtimeMod(now)
                .usrMod("SIMULATOR")
                .pgmMod("SIMULATOR")
                .modCnt(0)
                .dataCode("40")
                .cClient("001")
                .cOrderId(orderId)
                .cOrderTy(TransportOrderType.RELOCATION.getValue())
                .cOrderLn(1L)
                .cCoId(carrierId)
                .cCoTy(carrierType)
                .cZone(sourceZoneName)
                .build();
        h2OrderDJpaRepository.save(sourceH2OrderDEntity);

        // Target H2ORDERD: H2ORDERD_L 시퀀스 2회차 호출 (기존 +1 수동 증가 제거)
        H2OrderDEntity targetH2OrderDEntity = H2OrderDEntity.builder()
                .lineId(h2OrderDJpaRepository.findMaxLineId())
                .idocId(newIdoc.getLineId())
                .dtimeCre(now)
                .dtimeMod(now)
                .usrMod("SIMULATOR")
                .pgmMod("SIMULATOR")
                .modCnt(0)
                .dataCode("40")
                .cClient("001")
                .cOrderId(orderId)
                .cOrderTy(TransportOrderType.RELOCATION.getValue())
                .cOrderLn(1L)
                .cCoId(carrierId)
                .cCoTy(carrierType)
                .cZone(targetZoneName)
                .build();
        h2OrderDJpaRepository.save(targetH2OrderDEntity);
    }
}