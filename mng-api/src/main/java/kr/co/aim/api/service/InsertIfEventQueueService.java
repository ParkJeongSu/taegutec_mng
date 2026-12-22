package kr.co.aim.api.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import kr.co.aim.api.dto.insert.IfEventQueueDto;
import kr.co.aim.api.strategy.FactoryIfEventQueueStrategy;
import kr.co.aim.api.vo.insert.ops.InsertEventQueueReportVo;
import kr.co.aim.api.vo.insert.ops.TransportCancelReasonVo;
import kr.co.aim.common.Utils.TsidUtils;
import kr.co.aim.common.enums.*;
import kr.co.aim.common.record.TransactionInfo;
import kr.co.aim.domain.command.IfEventQueueCreateCommand;
import kr.co.aim.domain.command.TransportOrderStatusChangeCommand;
import kr.co.aim.domain.model.*;
import kr.co.aim.domain.repository.IfEventQueueRepository;
import kr.co.aim.domain.repository.PortDefRepository;
import kr.co.aim.domain.repository.TransportJobRepository;
import kr.co.aim.domain.repository.TransportOrderRepository;
import kr.co.aim.infra.persistence.entity.TransportOrderHistoryEntity;
import kr.co.aim.infra.persistence.mapper.PortMapper;
import kr.co.aim.infra.persistence.mapper.TransportJobMapper;
import kr.co.aim.infra.persistence.mapper.TransportOrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor // final 필드에 대한 생성자를 자동으로 만들어줍니다. (DI)
@Slf4j
@ConditionalOnProperty(name = "factory.type", havingValue = "insert")
public class InsertIfEventQueueService implements FactoryIfEventQueueStrategy {
    
    private final ObjectMapper objectMapper;
    private final TransportJobRepository transportJobRepository;
    private final TransportOrderRepository transportOrderRepository;
    private final IfEventQueueRepository ifEventQueueRepository;
    private final PortDefRepository portDefRepository;
    private final HistoryService historyService;
    private final TransportOrderMapper transportOrderMapper;

    @Override
    @Transactional(value = "mssqlTransactionManager",propagation = Propagation.REQUIRES_NEW)
    public void enqueueIfEventQueue(Object vo) {
        log.info("enqueueIfEventQueue logic start");
        // Java 17의 Pattern Matching 사용
        if (vo instanceof InsertEventQueueReportVo reportVo) {
            List<IfEventQueueDto> ifEventQueueDtoList = createEventQueueDto(reportVo);
            if(CollectionUtils.isNotEmpty(ifEventQueueDtoList)){
                Long groupId = null;
                int index = 1;
                if(ifEventQueueDtoList.size() > 1){
                    groupId = TsidUtils.nextId();
                }
                for(IfEventQueueDto  dto : ifEventQueueDtoList){

                    TransactionInfo tx = TransactionInfo.now(EventName.SAVE_INTERFACE_EVENT_LOG.getValue(),SystemName.MNG.getValue(), "");
                    // DTO 객체를 JSON 문자열로 직접 변환합니다.
                    String jsonPayload = "";
                    try {
                        //jsonPayload = objectMapper.writeValueAsString(dto);
                        jsonPayload = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(dto);
                    } catch (JsonProcessingException e) {
                        log.error("dto -> String error");
                        // 로깅 및 예외 처리
                        throw new RuntimeException("InterfaceEventLogDto를 JSON으로 변환하는 중 오류가 발생했습니다.", e);
                    }
                    log.info("Sending JSON Payload: {}", jsonPayload);
                    IfEventQueueCreateCommand command =
                            IfEventQueueCreateCommand
                                    .builder()
                                    .transactionInfo(tx)
                                    .eventType(dto.getEventType())
                                    .payload(jsonPayload)
                                    .ifStatus(IfEventQueueState.READY.getValue())
                                    .carrierName(dto.getCarrierName())
                                    .idocId(dto.getIdocId())
                                    .orderId(dto.getOrderId())
                                    .orderLineNumber(dto.getOrderLineNumber())
                                    .retryCNT(0)
                                    .errMSG("")
                                    .createTime(tx.eventTime())
                                    .groupId(groupId)
                                    .groupSeq(index)
                                    .build();
                    IfEventQueue interfaceEventLog = IfEventQueue.create(command);
                    ifEventQueueRepository.save(interfaceEventLog);
                    index++;
                }
            }
        }else {
            log.error("잘못된 객체 타입이 전달되었습니다: {}", vo != null ? vo.getClass().getName() : "null");
        }
        log.info("enqueueIfEventQueue logic end");
    }

    private List<IfEventQueueDto> createEventQueueDto(InsertEventQueueReportVo vo) {

        List<IfEventQueueDto> ifEventQueueDtoList = new ArrayList<>();
        String messageName = vo.getMessageName();
        if (StringUtils.equals(MessageList.LOAD_COMPLETE.getMessageName(), messageName)) {
            List<IfEventQueueDto> result = handleLoadCompleted(vo);
            if(ObjectUtils.isNotEmpty(result)){
                ifEventQueueDtoList.addAll(result);
            }
        } else if (StringUtils.equals(MessageList.UNLOAD_COMPLETE.getMessageName(), messageName)) {
            List<IfEventQueueDto> result = handleUnLoadCompleted(vo);
            if(ObjectUtils.isNotEmpty(result)){
                ifEventQueueDtoList.addAll(result);
            }
        } else if (StringUtils.equals(MessageList.CARRIER_SCANNED.getMessageName(), messageName)) {
            List<IfEventQueueDto> result = handleCarrierScanned(vo);
            if(ObjectUtils.isNotEmpty(result)){
                ifEventQueueDtoList.addAll(result);
            }
        } else if (StringUtils.equals(MessageList.CARRIER_LOCATION_CHANGED.getMessageName(), messageName)) {
            List<IfEventQueueDto> result = handleCarrierLocationChanged(vo);
            if(ObjectUtils.isNotEmpty(result)){
                ifEventQueueDtoList.addAll(result);
            }
        } else if (StringUtils.equals(MessageList.TRANSPORT_JOB_COMPLETED.getMessageName(), messageName)) {
            List<IfEventQueueDto> result = handleTransportJobCompleted(vo);
            if(ObjectUtils.isNotEmpty(result)){
                ifEventQueueDtoList.addAll(result);
            }
        } else if (StringUtils.equals(MessageList.TRANSPORT_JOB_REPLY.getMessageName(), messageName)) {
            List<IfEventQueueDto> result = handleTransportJobReply(vo);
            if(ObjectUtils.isNotEmpty(result)){
                ifEventQueueDtoList.addAll(result);
            }
        } else if (StringUtils.equals(MessageList.TRANSPORT_JOB_VALIDATION_REPLY.getMessageName(), messageName)) {
            List<IfEventQueueDto> result = handleTransportJobValidationReply(vo);
            if(ObjectUtils.isNotEmpty(result)){
                ifEventQueueDtoList.addAll(result);
            }
        } else if (StringUtils.equals(MessageList.TRANSPORT_JOB_STARTED.getMessageName(), messageName)) {
            List<IfEventQueueDto> result = handleTransportJobStarted(vo);
            if(ObjectUtils.isNotEmpty(result)){
                ifEventQueueDtoList.addAll(result);
            }
        } else if (StringUtils.equals(MessageList.TRANSPORT_JOB_CANCEL_STARTED.getMessageName(), messageName)) {
            List<IfEventQueueDto> result = handleTransportJobCancelStarted(vo);
            if(ObjectUtils.isNotEmpty(result)){
                ifEventQueueDtoList.addAll(result);
            }
        } else if (StringUtils.equals(MessageList.TRANSPORT_JOB_CANCEL_COMPLETED.getMessageName(), messageName)) {
            List<IfEventQueueDto> result = handleTransportJobCancelCompleted(vo);
            if(ObjectUtils.isNotEmpty(result)){
                ifEventQueueDtoList.addAll(result);
            }
        } else if(StringUtils.equals(MessageList.CARRIER_BLOCKED.getMessageName(), messageName)){
            List<IfEventQueueDto> result = handleCarrierBlocked(vo);
            if(ObjectUtils.isNotEmpty(result)){
                ifEventQueueDtoList.addAll(result);
            }
        }
        else if(StringUtils.equals(MessageList.CARRIER_UNBLOCKED.getMessageName(), messageName)){
            List<IfEventQueueDto> result = handleCarrierUnblocked(vo);
            if(ObjectUtils.isNotEmpty(result)){
                ifEventQueueDtoList.addAll(result);
            }
        }
        else if(StringUtils.equals(MessageList.TAKE_OFF_CARRIER.getMessageName(), messageName)){
            List<IfEventQueueDto> result = handleTakeOffCarrier(vo);
            if(ObjectUtils.isNotEmpty(result)){
                ifEventQueueDtoList.addAll(result);
            }
        }
        else{
            return ifEventQueueDtoList;
        }
        return ifEventQueueDtoList;
    }

    private List<IfEventQueueDto> handleCarrierUnblocked(InsertEventQueueReportVo vo){
        List<IfEventQueueDto>  ifEventQueueDtoList = new ArrayList<>();
        String messageName = vo.getMessageName();
        PortDef portDef = vo.getPortDef();
        Port port = vo.getPort();
        String transportJobName =  vo.getTransportJobName();
        String eventType = "";
        String transactionCode ="";
        String carrierName = vo.getCarrierName(); // 어떠한 경우에도 공백이 없음
        String idocId = "";
        String orderId = "";
        String orderLineNumber = "";
        String orderType = "";
        String errorText = "";
        // actualLocationId : Rack Location or location on conveyor on System
        String actualLocationId = vo.getActualRackLocationId();
        // unblocked message 를 수신하면, 해당 carrier를 상위 시스템에도
        // 도착보고를 다시해서 이동 가능한 상태임을 보고
        eventType = GALTransportStatus.ARRIVED_AT_RACK.name();
        transactionCode = GALTransportStatus.ARRIVED_AT_RACK.getValue();
        idocId = "";
        orderId = "";
        orderLineNumber = "";
        orderType = "";

        IfEventQueueDto dto = IfEventQueueDto
                .builder()
                .messageName(messageName)
                .eventType(eventType)
                .transactionCode(transactionCode)
                .carrierName(carrierName)
                .idocId(idocId)
                .orderId(orderId)
                .orderLineNumber(orderLineNumber)
                .orderType(orderType)
                .errorText(errorText)
                .actualWeight(vo.getActualWeight())
                .actualZoneName(vo.getActualZoneName())
                .actualLocationId(actualLocationId)
                .build();
        ifEventQueueDtoList.add(dto);

        return ifEventQueueDtoList;
    }

    private List<IfEventQueueDto> handleTakeOffCarrier(InsertEventQueueReportVo vo){
        List<IfEventQueueDto>  ifEventQueueDtoList = new ArrayList<>();
        String messageName = vo.getMessageName();
        PortDef portDef = vo.getPortDef();
        Port port = vo.getPort();
        String transportJobName =  vo.getTransportJobName();
        String eventType = "";
        String transactionCode ="";
        String carrierName = vo.getCarrierName(); // 어떠한 경우에도 공백이 없음
        String idocId = "";
        String orderId = "";
        String orderLineNumber = "";
        String orderType = "";
        String errorText = "";
        String galId = "";
        String actualWorkStationId = "";
        // actualLocationId : Rack Location or location on conveyor on System
        String actualLocationId = vo.getActualRackLocationId();
        // unblocked message 를 수신하면, 해당 carrier를 상위 시스템에도
        // 도착보고를 다시해서 이동 가능한 상태임을 보고

        eventType = GALTransportStatus.TAKE_OFF.name();
        transactionCode = GALTransportStatus.TAKE_OFF.getValue();

        Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
        if(optionalTransportJob.isPresent()){
            TransportJob transportJob = optionalTransportJob.get();
            Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
            TransportOrder transportOrder = null;
            if(optionalTransportOrder.isPresent()){
                transportOrder = optionalTransportOrder.get();
                idocId = transportOrder.getIdocId().toString();
                orderId = transportOrder.getTransportOrderId();
                orderLineNumber = "";
                orderType = transportOrder.getTransportType();
                galId = transportOrder.getGalId();
                if(ObjectUtils.isNotEmpty(portDef)){
                    actualWorkStationId = portDef.getWorkCenterName();
                    actualLocationId = portDef.getPortName();
                }
            }
        }

        IfEventQueueDto dto = IfEventQueueDto
                .builder()
                .messageName(messageName)
                .eventType(eventType)
                .transactionCode(transactionCode)
                .carrierName(carrierName)
                .idocId(idocId)
                .orderId(orderId)
                .galId(galId)
                .orderLineNumber(orderLineNumber)
                .orderType(orderType)
                .errorText(errorText)
                .actualWorkStationId(actualWorkStationId)
                .actualWeight(vo.getActualWeight())
                .actualZoneName(vo.getActualZoneName())
                .actualLocationId(actualLocationId)
                .build();
        ifEventQueueDtoList.add(dto);

        return ifEventQueueDtoList;
    }

    private List<IfEventQueueDto> handleCarrierBlocked(InsertEventQueueReportVo vo){
        List<IfEventQueueDto>  ifEventQueueDtoList = new ArrayList<>();
        String messageName = vo.getMessageName();
        PortDef portDef = vo.getPortDef();
        Port port = vo.getPort();
        String transportJobName =  vo.getTransportJobName();
        String eventType = "";
        String transactionCode ="";
        String carrierName = vo.getCarrierName(); // 어떠한 경우에도 공백이 없음
        String idocId = "";
        String orderId = "";
        String orderLineNumber = "";
        String orderType = "";
        String errorText = "";
        // actualLocationId : Rack Location or location on conveyor on System
        String actualLocationId = vo.getActualRackLocationId();
        // blocked message 를 수신하면, 해당 carrier를 상위 시스템에도
        // 해당 carrier 는 움직일수 없는 NotAllowedPickUp 상태임을 상위 시스템에 보고
        eventType = GALTransportStatus.NOT_ALLOWED_PICK_UP.name();
        transactionCode = GALTransportStatus.NOT_ALLOWED_PICK_UP.getValue();
        idocId = "";
        orderId = "";
        orderLineNumber = "";
        orderType = "";

        IfEventQueueDto dto = IfEventQueueDto
                .builder()
                .messageName(messageName)
                .eventType(eventType)
                .transactionCode(transactionCode)
                .carrierName(carrierName)
                .idocId(idocId)
                .orderId(orderId)
                .orderLineNumber(orderLineNumber)
                .orderType(orderType)
                .errorText(errorText)
                .actualWeight(vo.getActualWeight())
                .actualZoneName(vo.getActualZoneName())
                .actualLocationId(actualLocationId)
                .build();
        ifEventQueueDtoList.add(dto);

        return ifEventQueueDtoList;
    }

    private boolean hasBinEmpty(List<TransportCancelReasonVo> reasonList){
        if(CollectionUtils.isNotEmpty(reasonList)){
            for(TransportCancelReasonVo reason : reasonList){
                if(StringUtils.equals(TransportErrorCode.BIN_EMPTY.getValue(),reason.getCode())){
                    return true;
                }
            }
        }
        return false;
    }

    private List<IfEventQueueDto> handleTransportJobCancelCompleted(InsertEventQueueReportVo vo){
        List<IfEventQueueDto>  ifEventQueueDtoList = new ArrayList<>();
        String messageName = vo.getMessageName();
        PortDef portDef = vo.getPortDef();
        Port port = vo.getPort();
        String transportJobName =  vo.getTransportJobName();
        String eventType = "";
        String transactionCode ="";
        String carrierName = vo.getCarrierName(); // 어떠한 경우에도 공백이 없음
        String idocId = "";
        String orderId = "";
        String orderLineNumber = "";
        String orderType = "";
        List<TransportCancelReasonVo> reasonList = vo.getReasonList();
        String errorText = "";
        // actualLocationId : Rack Location or location on conveyor on System
        String actualLocationId = vo.getActualRackLocationId();
        // Bin Empty 에러가 포함되어있는 경우와, 그렇지 않은 경우
        // bin empty 에러가 포함되어있으면 무조건, 해당 로직 그외에는 n개의 보고

        if(hasBinEmpty(reasonList)){
            // outbound 시 꺼내려고 했는데 해당 bin 이 Empty 인 상태
            // Bin Empty 113 report
            // Shortage Outbound 82 report
            // Outbound order Done 90 report
            Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
            if(optionalTransportJob.isPresent()){
                TransportJob transportJob = optionalTransportJob.get();
                Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                TransportOrder transportOrder = null;
                if(optionalTransportOrder.isPresent()){
                    transportOrder = optionalTransportOrder.get();
                    eventType = GALTransportStatus.BIN_EMPTY.name();
                    transactionCode = GALTransportStatus.BIN_EMPTY.getValue();
                    idocId = transportOrder.getIdocId().toString();
                    orderId = transportOrder.getTransportOrderId();
                    orderLineNumber = "";
                    orderType = transportOrder.getTransportType();
                }
                else{
                    eventType = GALTransportStatus.BIN_EMPTY.name();
                    transactionCode = GALTransportStatus.BIN_EMPTY.getValue();
                    idocId = "";
                    orderId = "";
                    orderLineNumber = "";
                    orderType = transportJob.getTransportType();
                }
                // 113 report
                IfEventQueueDto dto = IfEventQueueDto
                        .builder()
                        .messageName(messageName)
                        .eventType(eventType)
                        .transactionCode(transactionCode)
                        .carrierName(carrierName)
                        .idocId(idocId)
                        .orderId(orderId)
                        .orderLineNumber(orderLineNumber)
                        .orderType(orderType)
                        .errorText(errorText)
                        .actualWeight(vo.getActualWeight())
                        .actualZoneName(vo.getActualZoneName())
                        .actualLocationId(actualLocationId)
                        .build();
                ifEventQueueDtoList.add(dto);

                // 82 report
                eventType = GALTransportStatus.SHORTAGE_OUTBOUND.name();
                transactionCode = GALTransportStatus.SHORTAGE_OUTBOUND.getValue();

                IfEventQueueDto dto2 = IfEventQueueDto
                        .builder()
                        .messageName(messageName)
                        .eventType(eventType)
                        .transactionCode(transactionCode)
                        .carrierName(carrierName)
                        .idocId(idocId)
                        .orderId(orderId)
                        .orderLineNumber(orderLineNumber)
                        .orderType(orderType)
                        .errorText(errorText)
                        .actualWeight(vo.getActualWeight())
                        .actualZoneName(vo.getActualZoneName())
                        .build();
                ifEventQueueDtoList.add(dto2);

                // 90 report
                eventType = GALTransportStatus.ORDER_DONE_OUTBOUND.name();
                transactionCode = GALTransportStatus.ORDER_DONE_OUTBOUND.getValue();

                IfEventQueueDto dto3 = IfEventQueueDto
                        .builder()
                        .messageName(messageName)
                        .eventType(eventType)
                        .transactionCode(transactionCode)
                        .carrierName(carrierName)
                        .idocId(idocId)
                        .orderId(orderId)
                        .orderLineNumber(orderLineNumber)
                        .orderType(orderType)
                        .errorText(errorText)
                        .actualWeight(vo.getActualWeight())
                        .actualZoneName(vo.getActualZoneName())
                        .actualLocationId(actualLocationId)
                        .build();
                ifEventQueueDtoList.add(dto3);

            }else{
                throw new RuntimeException("Not Exists TransportJob");
            }
        } else{
            // 그 외에 n 개의 errorCode를 받을 수 있는 상황

            Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
            if(optionalTransportJob.isPresent()){

                if(CollectionUtils.isNotEmpty(reasonList)){
                    boolean containHeight = false;
                    for(TransportCancelReasonVo reason : reasonList){
                        String code = reason.getCode();
                        if (StringUtils.contains(code, "HEIGHT")) {
                            containHeight = true;
                        }
                    }

                    TransportJob transportJob = optionalTransportJob.get();
                    Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                    TransportOrder transportOrder = null;
                    if(optionalTransportOrder.isPresent()){
                        transportOrder = optionalTransportOrder.get();
                        eventType = GALTransportStatus.ARRIVED_AT_WORKSTATION_WITH_ERROR.name();
                        transactionCode = GALTransportStatus.ARRIVED_AT_WORKSTATION_WITH_ERROR.getValue();
                        idocId = transportOrder.getIdocId().toString();
                        orderId = transportOrder.getTransportOrderId();
                        orderLineNumber = "";
                        orderType = transportOrder.getTransportType();
                    }
                    else{
                        eventType = GALTransportStatus.ARRIVED_AT_WORKSTATION_WITH_ERROR.name();
                        transactionCode = GALTransportStatus.ARRIVED_AT_WORKSTATION_WITH_ERROR.getValue();
                        idocId = "";
                        orderId = "";
                        orderLineNumber = "";
                        orderType = transportJob.getTransportType();
                    }

                    // 110 report
                    IfEventQueueDto dto = IfEventQueueDto
                            .builder()
                            .messageName(messageName)
                            .eventType(eventType)
                            .transactionCode(transactionCode)
                            .carrierName(carrierName)
                            .idocId(idocId)
                            .orderId(orderId)
                            .orderLineNumber(orderLineNumber)
                            .orderType(orderType)
                            .errorText(errorText)
                            .actualWorkStationId(portDef.getWorkCenterName())
                            .actualLocationId(port.getPortName())
                            .actualWeight(vo.getActualWeight())
                            .actualZoneName(vo.getActualZoneName())
                            .build();
                    ifEventQueueDtoList.add(dto);
                    // error code 만큼 111 Report
                    for(TransportCancelReasonVo reason : reasonList){

                        if(StringUtils.equals(DetailPortType.HORSESHOE_INBOUND.getValue(),portDef.getDetailPortType())){
                            errorText = reason.getMessage();

                            eventType = GALTransportStatus.ERROR_TEXT.name();
                            transactionCode = GALTransportStatus.ERROR_TEXT.getValue();
                            IfEventQueueDto dto2 = IfEventQueueDto
                                    .builder()
                                    .messageName(messageName)
                                    .eventType(eventType)
                                    .transactionCode(transactionCode)
                                    .carrierName(carrierName)
                                    .idocId(idocId)
                                    .orderId(orderId)
                                    .orderLineNumber(orderLineNumber)
                                    .orderType(orderType)
                                    .errorText(errorText)
                                    .actualWeight(vo.getActualWeight())
                                    .actualZoneName(vo.getActualZoneName())
                                    .actualWorkStationId(portDef.getWorkCenterName())
                                    .actualLocationId(port.getPortName())
                                    .build();
                            ifEventQueueDtoList.add(dto2);
                        }
                        else if(StringUtils.equals(DetailPortType.SCAN.getValue(),portDef.getDetailPortType())){
                            errorText = reason.getMessage();

                            eventType = GALTransportStatus.ERROR_TEXT.name();
                            transactionCode = GALTransportStatus.ERROR_TEXT.getValue();

                            List<String> detailPortTypes = new ArrayList<>();
                            List<String> portTypes = new ArrayList<>();

                            detailPortTypes.add(DetailPortType.HORSESHOE_INBOUND.getValue());
                            detailPortTypes.add(DetailPortType.BOTH_WORKSTATION.getValue());
                            detailPortTypes.add(DetailPortType.INBOUND.getValue());

                            portTypes.add(PortType.INPUT.getValue());
                            portTypes.add(PortType.BOTH.getValue());
                            String workStationId = "";
                            if(StringUtils.isBlank(transportOrder.getWorkStationId())){
                                workStationId = portDef.getWorkCenterName();
                            }
                            else{
                                workStationId = transportOrder.getWorkStationId();
                            }
                            ;
                            List<PortDef> sourcePortDefList = portDefRepository.findByWorkCenterNameAndDetailPortTypeInAndPortTypeIn(
                                    workStationId,
                                    detailPortTypes,
                                    portTypes
                            );

                            PortDef sourcePortDef = sourcePortDefList.get(0);

                            IfEventQueueDto dto1 = IfEventQueueDto
                                    .builder()
                                    .messageName(messageName)
                                    .eventType(eventType)
                                    .transactionCode(transactionCode)
                                    .carrierName(carrierName)
                                    .idocId(idocId)
                                    .orderId(orderId)
                                    .orderLineNumber(orderLineNumber)
                                    .orderType(orderType)
                                    .errorText(errorText)
                                    .actualWeight(vo.getActualWeight())
                                    .actualZoneName(vo.getActualZoneName())
                                    .actualWorkStationId(sourcePortDef.getWorkCenterName())
                                    .actualLocationId(sourcePortDef.getPortName())
                                    .build();
                            ifEventQueueDtoList.add(dto1);
                        }
                        else {
                            if(containHeight){
                                errorText = reason.getMessage();

                                eventType = GALTransportStatus.ERROR_TEXT.name();
                                transactionCode = GALTransportStatus.ERROR_TEXT.getValue();

                                List<String> detailPortTypes = new ArrayList<>();
                                List<String> portTypes = new ArrayList<>();

                                detailPortTypes.add(DetailPortType.HORSESHOE_INBOUND.getValue());
                                detailPortTypes.add(DetailPortType.BOTH_WORKSTATION.getValue());
                                detailPortTypes.add(DetailPortType.INBOUND.getValue());

                                portTypes.add(PortType.INPUT.getValue());
                                portTypes.add(PortType.BOTH.getValue());
                                String workStationId = "";
                                if(StringUtils.isBlank(transportOrder.getWorkStationId())){
                                    workStationId = portDef.getWorkCenterName();
                                }
                                else{
                                    workStationId = transportOrder.getWorkStationId();
                                }
                                ;
                                List<PortDef> sourcePortDefList = portDefRepository.findByWorkCenterNameAndDetailPortTypeInAndPortTypeIn(
                                        workStationId,
                                        detailPortTypes,
                                        portTypes
                                );

                                PortDef sourcePortDef = sourcePortDefList.get(0);

                                IfEventQueueDto dto1 = IfEventQueueDto
                                        .builder()
                                        .messageName(messageName)
                                        .eventType(eventType)
                                        .transactionCode(transactionCode)
                                        .carrierName(carrierName)
                                        .idocId(idocId)
                                        .orderId(orderId)
                                        .orderLineNumber(orderLineNumber)
                                        .orderType(orderType)
                                        .errorText(errorText)
                                        .actualWeight(vo.getActualWeight())
                                        .actualZoneName(vo.getActualZoneName())
                                        .actualWorkStationId(sourcePortDef.getWorkCenterName())
                                        .actualLocationId(sourcePortDef.getPortName())
                                        .build();
                                ifEventQueueDtoList.add(dto1);
                            }
                            else{
                                errorText = reason.getMessage();

                                eventType = GALTransportStatus.ERROR_TEXT.name();
                                transactionCode = GALTransportStatus.ERROR_TEXT.getValue();

                                List<String> detailPortTypes = new ArrayList<>();
                                List<String> portTypes = new ArrayList<>();

                                detailPortTypes.add(DetailPortType.HORSESHOE_INBOUND.getValue());
                                detailPortTypes.add(DetailPortType.BOTH_WORKSTATION.getValue());
                                detailPortTypes.add(DetailPortType.INBOUND.getValue());

                                portTypes.add(PortType.INPUT.getValue());
                                portTypes.add(PortType.BOTH.getValue());
                                String workStationId = "";
                                if(StringUtils.isBlank(transportOrder.getWorkStationId())){
                                    workStationId = portDef.getWorkCenterName();
                                }
                                else{
                                    workStationId = transportOrder.getWorkStationId();
                                }
                                ;
                                List<PortDef> sourcePortDefList = portDefRepository.findByWorkCenterNameAndDetailPortTypeInAndPortTypeIn(
                                        workStationId,
                                        detailPortTypes,
                                        portTypes
                                );

                                PortDef sourcePortDef = sourcePortDefList.get(0);

                                IfEventQueueDto dto1 = IfEventQueueDto
                                        .builder()
                                        .messageName(messageName)
                                        .eventType(eventType)
                                        .transactionCode(transactionCode)
                                        .carrierName(carrierName)
                                        .idocId(idocId)
                                        .orderId(orderId)
                                        .orderLineNumber(orderLineNumber)
                                        .orderType(orderType)
                                        .errorText(errorText)
                                        .actualWeight(vo.getActualWeight())
                                        .actualZoneName(vo.getActualZoneName())
                                        .actualWorkStationId(sourcePortDef.getWorkCenterName())
                                        .actualLocationId(sourcePortDef.getPortName())
                                        .build();
                                ifEventQueueDtoList.add(dto1);

                                IfEventQueueDto dto2 = IfEventQueueDto
                                        .builder()
                                        .messageName(messageName)
                                        .eventType(eventType)
                                        .transactionCode(transactionCode)
                                        .carrierName(carrierName)
                                        .idocId(idocId)
                                        .orderId(orderId)
                                        .orderLineNumber(orderLineNumber)
                                        .orderType(orderType)
                                        .errorText(errorText)
                                        .actualWeight(vo.getActualWeight())
                                        .actualZoneName(vo.getActualZoneName())
                                        .actualWorkStationId(portDef.getWorkCenterName())
                                        .actualLocationId(port.getPortName())
                                        .build();
                                ifEventQueueDtoList.add(dto2);
                            }
                        }
                    }
                }
            }else{
                throw new RuntimeException("Not Exists TransportJob");
            }
        }

        return ifEventQueueDtoList;
    }

    private List<IfEventQueueDto> handleTransportJobCancelStarted(InsertEventQueueReportVo vo){
        List<IfEventQueueDto>  ifEventQueueDtoList = new ArrayList<>();
        return ifEventQueueDtoList;
    }

    private List<IfEventQueueDto> handleTransportJobStarted(InsertEventQueueReportVo vo){
        List<IfEventQueueDto>  ifEventQueueDtoList = new ArrayList<>();
        String messageName = vo.getMessageName();
        PortDef portDef = vo.getPortDef();
        Port port = vo.getPort();
        String transportJobName =  vo.getTransportJobName();
        String eventType = "";
        String transactionCode ="";
        String carrierName = vo.getCarrierName(); // 어떠한 경우에도 공백이 없음
        String galId = "";
        String idocId = "";
        String orderId = "";
        String orderLineNumber = "";
        String orderType = "";
        String errorText = "";
        String actualWorkStationId = "";
        // actualLocationId : Rack Location or location on conveyor on System
        String actualLocationId = vo.getActualRackLocationId();
        TransactionInfo tx = TransactionInfo.now(messageName,"","");

        // GAL에 의한 반송은 TransportJob 이 존재
        // WCS 자체적인 반송은 TransportJob 이 존재하지 않음
        // Type : Inbound Case
        // Type : Outbound Case
        // Type : Relocation Case
        // 6 Released report
        if(StringUtils.equals(SystemName.GAL.getValue(), vo.getRequestSource())){
            Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
            if(optionalTransportJob.isPresent()){
                TransportJob transportJob = optionalTransportJob.get();
                Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                TransportOrder transportOrder = null;
                if(optionalTransportOrder.isPresent()){
                    transportOrder = optionalTransportOrder.get();
                    if(StringUtils.equals(TransportOrderType.OUTBOUND.getValue(), transportOrder.getTransportType())){
                        if(!StringUtils.equals(TransportOrderStatus.STARTED.getValue(),transportOrder.getTransportStatus())){
                            eventType = GALTransportStatus.RELEASED.name();
                            transactionCode = GALTransportStatus.RELEASED.getValue();
                            idocId = transportOrder.getIdocId().toString();
                            orderId = transportOrder.getTransportOrderId();
                            orderLineNumber = "";
                            orderType = transportOrder.getTransportType();
                            galId = transportOrder.getGalId();
                            actualWorkStationId = transportOrder.getWorkStationId();

                        }else{
                            return null;
                        }

                    }else if(StringUtils.equals(TransportOrderType.INBOUND.getValue(), transportOrder.getTransportType())){
                        return null;
                    }
                    else if(StringUtils.equals(TransportOrderType.RELOCATION.getValue(), transportOrder.getTransportType())){
                        return null;
                    }

                }
                else{
                    throw new RuntimeException("Not Exists TransportOrder");
                }
            }else{
                throw new RuntimeException("Not Exists TransportJob");
            }
        }else {
            eventType = GALTransportStatus.RELEASED.name();
            transactionCode = GALTransportStatus.RELEASED.getValue();
            idocId = "";
            orderId = "";
            orderLineNumber = "";
            orderType = vo.getOrderType();
        }

        IfEventQueueDto dto = IfEventQueueDto
                .builder()
                .transportJobName(transportJobName)
                .messageName(messageName)
                .eventType(eventType)
                .transactionCode(transactionCode)
                .carrierName(carrierName)
                .idocId(idocId)
                .galId(galId)
                .orderId(orderId)
                .orderLineNumber(orderLineNumber)
                .orderType(orderType)
                .errorText(errorText)
                .actualWorkStationId(actualWorkStationId)
                .actualWeight(vo.getActualWeight())
                .actualZoneName(vo.getActualZoneName())
                .actualLocationId(actualLocationId)
                .build();
        ifEventQueueDtoList.add(dto);

        return ifEventQueueDtoList;
    }

    private List<IfEventQueueDto> handleTransportJobValidationReply(InsertEventQueueReportVo vo){
        List<IfEventQueueDto>  ifEventQueueDtoList = new ArrayList<>();
        String messageName = vo.getMessageName();
        PortDef portDef = vo.getPortDef();
        Port port = vo.getPort();

        String transportJobName =  vo.getTransportJobName();
        String eventType = "";
        String transactionCode ="";
        String carrierName = vo.getCarrierName(); // 어떠한 경우에도 공백이 없음
        String idocId = "";
        String orderId = "";
        String orderLineNumber = "";
        String orderType = "";
        String errorText = "";
        // actualLocationId : Rack Location or location on conveyor on System
        String actualLocationId = vo.getActualRackLocationId();
        String actualWorkStationId = "";
        String galId = "";
        String resultCode = vo.getResultCode();
        String resultMessage = vo.getResultMessage();

        // 무조건 TransportJob 은 존재
        // reply 는 무조건 gal에 의한 order 후 reply
        // Type : Inbound Case
        // Type : Outbound Case
        // Type : Relocation Case
        // 2 Accept report
        Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
        if(optionalTransportJob.isPresent()){
            TransportJob transportJob = optionalTransportJob.get();
            Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
            TransportOrder transportOrder = null;
            if(optionalTransportOrder.isPresent()){
                transportOrder = optionalTransportOrder.get();

                if(StringUtils.equals(resultCode , ResultCode.OK.getValue())){

                    eventType = GALTransportStatus.ACCEPT.name();
                    transactionCode = GALTransportStatus.ACCEPT.getValue();
                    idocId = transportOrder.getIdocId().toString();
                    orderId = transportOrder.getTransportOrderId();
                    orderLineNumber = "";
                    orderType = transportOrder.getTransportType();
                    galId =  transportOrder.getGalId();
                    if( ObjectUtils.isNotEmpty(portDef)){
                        actualWorkStationId = portDef.getWorkCenterName();
                        actualLocationId = portDef.getLocationId();
                    }
                    if(StringUtils.equals(transportOrder.getTransportType(),TransportOrderType.OUTBOUND.getValue())){
                        actualWorkStationId = transportOrder.getWorkStationId();
                    }

                    IfEventQueueDto dto = IfEventQueueDto
                            .builder()
                            .transportJobName(transportJobName)
                            .messageName(messageName)
                            .eventType(eventType)
                            .transactionCode(transactionCode)
                            .carrierName(carrierName)
                            .idocId(idocId)
                            .galId(galId)
                            .orderId(orderId)
                            .orderLineNumber(orderLineNumber)
                            .orderType(orderType)
                            .errorText(errorText)
                            .actualWeight(vo.getActualWeight())
                            .actualZoneName(vo.getActualZoneName())
                            .actualLocationId(actualLocationId)
                            .actualWorkStationId(actualWorkStationId)
                            .build();
                    ifEventQueueDtoList.add(dto);

                }
                else
                {
                    if(StringUtils.equals(TransportOrderType.OUTBOUND.getValue(), transportOrder.getTransportType())){
                        eventType = GALTransportStatus.SHORTAGE_OUTBOUND.name();
                        transactionCode = GALTransportStatus.SHORTAGE_OUTBOUND.getValue();
                        idocId = transportOrder.getIdocId().toString();
                        orderId = transportOrder.getTransportOrderId();
                        orderLineNumber = "";
                        orderType = transportOrder.getTransportType();
                        galId =  transportOrder.getGalId();
                        if( ObjectUtils.isNotEmpty(portDef) ){
                            actualWorkStationId = portDef.getWorkCenterName();
                            actualLocationId = portDef.getLocationId();
                        }

                        IfEventQueueDto dto = IfEventQueueDto
                                .builder()
                                .transportJobName(transportJobName)
                                .messageName(messageName)
                                .eventType(eventType)
                                .transactionCode(transactionCode)
                                .carrierName(carrierName)
                                .idocId(idocId)
                                .galId(galId)
                                .orderId(orderId)
                                .orderLineNumber(orderLineNumber)
                                .orderType(orderType)
                                .errorText(errorText)
                                .actualWeight(vo.getActualWeight())
                                .actualZoneName(vo.getActualZoneName())
                                .actualLocationId(actualLocationId)
                                .actualWorkStationId(actualWorkStationId)
                                .build();
                        ifEventQueueDtoList.add(dto);

                        eventType = GALTransportStatus.ORDER_DONE_OUTBOUND.name();
                        transactionCode = GALTransportStatus.ORDER_DONE_OUTBOUND.getValue();
                        idocId = transportOrder.getIdocId().toString();
                        orderId = transportOrder.getTransportOrderId();
                        orderLineNumber = "";
                        orderType = transportOrder.getTransportType();
                        galId =  transportOrder.getGalId();

                        IfEventQueueDto dto2 = IfEventQueueDto
                                .builder()
                                .transportJobName(transportJobName)
                                .messageName(messageName)
                                .eventType(eventType)
                                .transactionCode(transactionCode)
                                .carrierName(carrierName)
                                .idocId(idocId)
                                .galId(galId)
                                .orderId(orderId)
                                .orderLineNumber(orderLineNumber)
                                .orderType(orderType)
                                .errorText(errorText)
                                .actualWeight(vo.getActualWeight())
                                .actualZoneName(vo.getActualZoneName())
                                .actualLocationId(actualLocationId)
                                .actualWorkStationId(actualWorkStationId)
                                .build();
                        ifEventQueueDtoList.add(dto2);
                    }
                }
            }
            else{
                throw new RuntimeException("Not Exists TransportOrder");
            }
        }else{
            throw new RuntimeException("Not Exists TransportJob");
        }

        return ifEventQueueDtoList;
    }

    private List<IfEventQueueDto> handleTransportJobReply(InsertEventQueueReportVo vo){
        List<IfEventQueueDto>  ifEventQueueDtoList = new ArrayList<>();
        String messageName = vo.getMessageName();
        PortDef portDef = vo.getPortDef();
        Port port = vo.getPort();
        String transportJobName =  vo.getTransportJobName();
        String eventType = "";
        String transactionCode ="";
        String carrierName = vo.getCarrierName(); // 어떠한 경우에도 공백이 없음
        String idocId = "";
        String orderId = "";
        String orderLineNumber = "";
        String orderType = "";
        String errorText = "";
        // actualLocationId : Rack Location or location on conveyor on System
        String actualLocationId = vo.getActualRackLocationId();
        String actualWorkStationId = "";
        String galId = "";
        String resultCode = vo.getResultCode();
        String resultMessage = vo.getResultMessage();

        // 무조건 TransportJob 은 존재
        // reply 는 무조건 gal에 의한 order 후 reply
        // Type : Inbound Case
        // Type : Outbound Case
        // Type : Relocation Case
        // 2 Accept report
        Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
        if(optionalTransportJob.isPresent()){
            TransportJob transportJob = optionalTransportJob.get();
            Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
            TransportOrder transportOrder = null;
            if(optionalTransportOrder.isPresent()){
                transportOrder = optionalTransportOrder.get();

                if(StringUtils.equals(resultCode , ResultCode.OK.getValue())){
                    if(
                            StringUtils.equals(TransportOrderType.INBOUND.getValue(), transportOrder.getTransportType())
                            || StringUtils.equals(TransportOrderType.RELOCATION.getValue(), transportOrder.getTransportType())
                            || StringUtils.equals(TransportOrderType.OUTBOUND.getValue(), transportOrder.getTransportType())
                    ){
                        eventType = GALTransportStatus.ACCEPT.name();
                        transactionCode = GALTransportStatus.ACCEPT.getValue();
                        idocId = transportOrder.getIdocId().toString();
                        orderId = transportOrder.getTransportOrderId();
                        orderLineNumber = "";
                        orderType = transportOrder.getTransportType();
                        galId =  transportOrder.getGalId();
                        if( ObjectUtils.isNotEmpty(portDef)){
                            actualWorkStationId = portDef.getWorkCenterName();
                            actualLocationId = portDef.getLocationId();
                        }
                        if(StringUtils.equals(transportOrder.getTransportType(),TransportOrderType.OUTBOUND.getValue())){
                            actualWorkStationId = transportOrder.getWorkStationId();
                        }

                        IfEventQueueDto dto = IfEventQueueDto
                                .builder()
                                .transportJobName(transportJobName)
                                .messageName(messageName)
                                .eventType(eventType)
                                .transactionCode(transactionCode)
                                .carrierName(carrierName)
                                .idocId(idocId)
                                .galId(galId)
                                .orderId(orderId)
                                .orderLineNumber(orderLineNumber)
                                .orderType(orderType)
                                .errorText(resultMessage)
                                .actualWeight(vo.getActualWeight())
                                .actualZoneName(vo.getActualZoneName())
                                .actualLocationId(actualLocationId)
                                .actualWorkStationId(actualWorkStationId)
                                .build();
                        ifEventQueueDtoList.add(dto);
                    }
                }
                else
                {
                    if(StringUtils.equals(TransportOrderType.OUTBOUND.getValue(), transportOrder.getTransportType())){

                        eventType = GALTransportStatus.ERROR.name();
                        transactionCode = GALTransportStatus.ERROR.getValue();
                        idocId = transportOrder.getIdocId().toString();
                        orderId = transportOrder.getTransportOrderId();
                        orderLineNumber = "";
                        orderType = transportOrder.getTransportType();
                        galId =  transportOrder.getGalId();

                        if( ObjectUtils.isNotEmpty(portDef) ){
                            actualWorkStationId = portDef.getWorkCenterName();
                            actualLocationId = portDef.getLocationId();
                        }

                        IfEventQueueDto dto = IfEventQueueDto
                                .builder()
                                .transportJobName(transportJobName)
                                .messageName(messageName)
                                .eventType(eventType)
                                .transactionCode(transactionCode)
                                .carrierName(carrierName)
                                .idocId(idocId)
                                .galId(galId)
                                .orderId(orderId)
                                .orderLineNumber(orderLineNumber)
                                .orderType(orderType)
                                .actualWeight(vo.getActualWeight())
                                .actualZoneName(vo.getActualZoneName())
                                .actualLocationId(actualLocationId)
                                .actualWorkStationId(actualWorkStationId)
                                .errorText(resultMessage)
                                .build();
                        ifEventQueueDtoList.add(dto);
                    }else if(StringUtils.equals(TransportOrderType.INBOUND.getValue(), transportOrder.getTransportType())){

                    }
                    else if(StringUtils.equals(TransportOrderType.RELOCATION.getValue(), transportOrder.getTransportType())){
                        eventType = GALTransportStatus.SHORTAGE_RELOCATION.name();
                        transactionCode = GALTransportStatus.SHORTAGE_RELOCATION.getValue();
                        idocId = transportOrder.getIdocId().toString();
                        orderId = transportOrder.getTransportOrderId();
                        orderLineNumber = "";
                        orderType = transportOrder.getTransportType();
                        galId =  transportOrder.getGalId();
                        if( ObjectUtils.isNotEmpty(portDef) ){
                            actualWorkStationId = portDef.getWorkCenterName();
                            actualLocationId = portDef.getLocationId();
                        }

                        IfEventQueueDto dto = IfEventQueueDto
                                .builder()
                                .transportJobName(transportJobName)
                                .messageName(messageName)
                                .eventType(eventType)
                                .transactionCode(transactionCode)
                                .carrierName(carrierName)
                                .idocId(idocId)
                                .galId(galId)
                                .orderId(orderId)
                                .orderLineNumber(orderLineNumber)
                                .orderType(orderType)
                                .errorText(errorText)
                                .actualWeight(vo.getActualWeight())
                                .actualZoneName(vo.getActualZoneName())
                                .actualLocationId(actualLocationId)
                                .actualWorkStationId(actualWorkStationId)
                                .build();
                        ifEventQueueDtoList.add(dto);

                        eventType = GALTransportStatus.ORDER_DONE_RELOCATION.name();
                        transactionCode = GALTransportStatus.ORDER_DONE_RELOCATION.getValue();
                        idocId = transportOrder.getIdocId().toString();
                        orderId = transportOrder.getTransportOrderId();
                        orderLineNumber = "";
                        orderType = transportOrder.getTransportType();
                        galId =  transportOrder.getGalId();

                        IfEventQueueDto dto2 = IfEventQueueDto
                                .builder()
                                .transportJobName(transportJobName)
                                .messageName(messageName)
                                .eventType(eventType)
                                .transactionCode(transactionCode)
                                .carrierName(carrierName)
                                .idocId(idocId)
                                .galId(galId)
                                .orderId(orderId)
                                .orderLineNumber(orderLineNumber)
                                .orderType(orderType)
                                .errorText(errorText)
                                .actualWeight(vo.getActualWeight())
                                .actualZoneName(vo.getActualZoneName())
                                .actualLocationId(actualLocationId)
                                .actualWorkStationId(actualWorkStationId)
                                .build();
                        ifEventQueueDtoList.add(dto2);
                    }
                }
            }
            else{
                throw new RuntimeException("Not Exists TransportOrder");
            }
        }else{
            throw new RuntimeException("Not Exists TransportJob");
        }

        return ifEventQueueDtoList;
    }

    private List<IfEventQueueDto> handleTransportJobCompleted(InsertEventQueueReportVo vo){
        List<IfEventQueueDto>  ifEventQueueDtoList = new ArrayList<>();
        String messageName = vo.getMessageName();
        PortDef portDef = vo.getPortDef();
        Port port = vo.getPort();

        String transportJobName =  vo.getTransportJobName();
        String eventType = "";
        String transactionCode ="";
        String carrierName = vo.getCarrierName(); // 어떠한 경우에도 공백이 없음
        String idocId = "";
        String galId = "";
        String orderId = "";
        String orderLineNumber = "";
        String orderType = "";
        String errorText = "";
        String requestZoneName = "";
        String actualWorkStationId = "";
        // actualLocationId : Rack Location or location on conveyor on System
        String actualLocationId = vo.getActualRackLocationId();
        // 무조건 TransportJob 은 존재

        // Type : Inbound Case
        // 107 Arrival at Rack report
        // 92 Inbound order Done report

        // Type : Outbound Case
        // 109 Out of Rack report

        // Type : Relocation Case
        // #1 orderId 가 존재하면
        // 107 Arrival at Rack report
        // 94 Relocation order confirmation report

        // #2 orderId 가 존재하지 않는다면
        // 114 internal Relocation report
        TransportOrder transportOrder = null;
        if(StringUtils.isNotBlank(transportJobName)){
            Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
            if(optionalTransportJob.isPresent()){
                TransportJob transportJob = optionalTransportJob.get();

                if(StringUtils.equals(SystemName.GAL.getValue(), transportJob.getRequestSource())){
                    // GAL order 에 의한 반송
                    Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                    if(optionalTransportOrder.isPresent()){
                        transportOrder = optionalTransportOrder.get();
                    }
                    else{
                        throw new RuntimeException("Not Exists TransportOrder");
                    }
                    if(StringUtils.equals(TransportOrderType.OUTBOUND.getValue(), transportOrder.getTransportType())){
//                        if(optionalPortDef.isPresent()){
//                            portDef = optionalPortDef.get();
//                            actualWorkStationId = portDef.getWorkCenterName();
//                        }
//                        eventType = GALTransportStatus.OUT_OF_RACK.name();
//                        transactionCode = GALTransportStatus.OUT_OF_RACK.getValue();
//                        idocId = transportOrder.getIdocId().toString();
//                        orderId = transportOrder.getTransportOrderId();
//                        orderLineNumber = "";
//                        orderType = transportOrder.getTransportType();
//                        galId = transportOrder.getGalId();
//                        IfEventQueueDto dto = IfEventQueueDto
//                                .builder()
//                                .transportJobName(transportJobName)
//                                .messageName(messageName)
//                                .eventType(eventType)
//                                .transactionCode(transactionCode)
//                                .carrierName(carrierName)
//                                .idocId(idocId)
//                                .galId(galId)
//                                .orderId(orderId)
//                                .orderLineNumber(orderLineNumber)
//                                .orderType(orderType)
//                                .errorText(errorText)
//                                .actualWorkStationId(actualWorkStationId)
//                                .actualWeight(vo.getActualWeight())
//                                .actualZoneName(vo.getActualZoneName())
//                                .actualLocationId(actualLocationId)
//                                .build();
//                        ifEventQueueDtoList.add(dto);
                    }
                    else if(StringUtils.equals(TransportOrderType.INBOUND.getValue(), transportOrder.getTransportType())){
                        eventType = GALTransportStatus.ARRIVED_AT_RACK.name();
                        transactionCode = GALTransportStatus.ARRIVED_AT_RACK.getValue();
                        idocId = transportOrder.getIdocId().toString();
                        orderId = transportOrder.getTransportOrderId();
                        orderLineNumber = "";
                        orderType = transportOrder.getTransportType();
                        requestZoneName = transportOrder.getRequestedZoneName();
                        galId = transportOrder.getGalId();
                        actualWorkStationId = transportOrder.getWorkStationId();
                        IfEventQueueDto dto = IfEventQueueDto
                                .builder()
                                .transportJobName(transportJobName)
                                .messageName(messageName)
                                .eventType(eventType)
                                .transactionCode(transactionCode)
                                .carrierName(carrierName)
                                .idocId(idocId)
                                .galId(galId)
                                .orderId(orderId)
                                .orderLineNumber(orderLineNumber)
                                .orderType(orderType)
                                .errorText(errorText)
                                .actualWorkStationId(actualWorkStationId)
                                .actualWeight(vo.getActualWeight())
                                .requestedZoneName(requestZoneName)
                                .actualZoneName(vo.getActualZoneName())
                                .actualLocationId(actualLocationId)
                                .build();
                        ifEventQueueDtoList.add(dto);

                        eventType = GALTransportStatus.ORDER_DONE_INBOUND.name();
                        transactionCode = GALTransportStatus.ORDER_DONE_INBOUND.getValue();
                        idocId = transportOrder.getIdocId().toString();
                        orderId = transportOrder.getTransportOrderId();
                        orderLineNumber = "";
                        orderType = transportOrder.getTransportType();
                        requestZoneName = transportOrder.getRequestedZoneName();
                        galId = transportOrder.getGalId();
                        IfEventQueueDto dto2 = IfEventQueueDto
                                .builder()
                                .transportJobName(transportJobName)
                                .messageName(messageName)
                                .eventType(eventType)
                                .transactionCode(transactionCode)
                                .carrierName(carrierName)
                                .idocId(idocId)
                                .galId(galId)
                                .orderId(orderId)
                                .orderLineNumber(orderLineNumber)
                                .orderType(orderType)
                                .errorText(errorText)
                                .actualWorkStationId(actualWorkStationId)
                                .actualWeight(vo.getActualWeight())
                                .requestedZoneName(requestZoneName)
                                .actualZoneName(vo.getActualZoneName())
                                .actualLocationId(actualLocationId)
                                .build();
                        ifEventQueueDtoList.add(dto2);
                    }
                    else if(StringUtils.equals(TransportOrderType.RELOCATION.getValue(), transportOrder.getTransportType())){
                        eventType = GALTransportStatus.ARRIVED_AT_RACK.name();
                        transactionCode = GALTransportStatus.ARRIVED_AT_RACK.getValue();
                        idocId = transportOrder.getIdocId().toString();
                        orderId = transportOrder.getTransportOrderId();
                        orderLineNumber = "";
                        galId = transportOrder.getGalId();
                        orderType = transportOrder.getTransportType();
                        requestZoneName = transportOrder.getRequestedZoneName();
                        IfEventQueueDto dto = IfEventQueueDto
                                .builder()
                                .transportJobName(transportJobName)
                                .messageName(messageName)
                                .eventType(eventType)
                                .transactionCode(transactionCode)
                                .carrierName(carrierName)
                                .idocId(idocId)
                                .galId(galId)
                                .orderId(orderId)
                                .orderLineNumber(orderLineNumber)
                                .orderType(orderType)
                                .errorText(errorText)
                                .actualWeight(vo.getActualWeight())
                                .requestedZoneName(requestZoneName)
                                .actualZoneName(vo.getActualZoneName())
                                .actualLocationId(actualLocationId)
                                .build();
                        ifEventQueueDtoList.add(dto);

                        eventType = GALTransportStatus.ORDER_DONE_RELOCATION.name();
                        transactionCode = GALTransportStatus.ORDER_DONE_RELOCATION.getValue();
                        idocId = transportOrder.getIdocId().toString();
                        orderId = transportOrder.getTransportOrderId();
                        orderLineNumber = "";
                        galId = transportOrder.getGalId();
                        orderType = transportOrder.getTransportType();
                        requestZoneName = transportOrder.getRequestedZoneName();
                        IfEventQueueDto dto2 = IfEventQueueDto
                                .builder()
                                .transportJobName(transportJobName)
                                .messageName(messageName)
                                .eventType(eventType)
                                .transactionCode(transactionCode)
                                .carrierName(carrierName)
                                .idocId(idocId)
                                .galId(galId)
                                .orderId(orderId)
                                .orderLineNumber(orderLineNumber)
                                .orderType(orderType)
                                .errorText(errorText)
                                .actualWeight(vo.getActualWeight())
                                .requestedZoneName(requestZoneName)
                                .actualZoneName(vo.getActualZoneName())
                                .actualLocationId(actualLocationId)
                                .build();
                        ifEventQueueDtoList.add(dto2);
                    }
                    else{
                        throw new RuntimeException("TransportOrderType Error");
                    }
                }
                else if(StringUtils.equals(SystemName.WCS.getValue(), transportJob.getRequestSource())){
                    // WCS 자체 반송
                    // R :내부적인 relocation이 발생한 case
                    // 114
                    // 그 외에는
                    // outbound : OutOfRack
                    // inbound : ArrivedAtRack
                    if(StringUtils.equals(TransportOrderType.OUTBOUND.getValue(), transportJob.getTransportType())){
                        if( ObjectUtils.isNotEmpty(portDef) ){
                            actualWorkStationId = portDef.getWorkCenterName();
                        }
                        eventType = GALTransportStatus.OUT_OF_RACK.name();
                        transactionCode = GALTransportStatus.OUT_OF_RACK.getValue();
                        idocId = "";
                        orderId = "";
                        orderLineNumber = "";
                        orderType = transportJob.getTransportType();
                        IfEventQueueDto dto = IfEventQueueDto
                                .builder()
                                .transportJobName(transportJobName)
                                .messageName(messageName)
                                .eventType(eventType)
                                .transactionCode(transactionCode)
                                .carrierName(carrierName)
                                .idocId(idocId)
                                .orderId(orderId)
                                .orderLineNumber(orderLineNumber)
                                .orderType(orderType)
                                .errorText(errorText)
                                .actualWorkStationId(actualWorkStationId)
                                .actualWeight(vo.getActualWeight())
                                .actualZoneName(vo.getActualZoneName())
                                .actualLocationId(actualLocationId)
                                .build();
                        ifEventQueueDtoList.add(dto);
                    }
                    else if(StringUtils.equals(TransportOrderType.INBOUND.getValue(), transportJob.getTransportType())){
                        eventType = GALTransportStatus.ARRIVED_AT_RACK.name();
                        transactionCode = GALTransportStatus.ARRIVED_AT_RACK.getValue();
                        idocId = "";
                        orderId = "";
                        orderLineNumber = "";
                        orderType = transportJob.getTransportType();
                        IfEventQueueDto dto = IfEventQueueDto
                                .builder()
                                .transportJobName(transportJobName)
                                .messageName(messageName)
                                .eventType(eventType)
                                .transactionCode(transactionCode)
                                .carrierName(carrierName)
                                .idocId(idocId)
                                .orderId(orderId)
                                .orderLineNumber(orderLineNumber)
                                .orderType(orderType)
                                .errorText(errorText)
                                .actualWeight(vo.getActualWeight())
                                .actualZoneName(vo.getActualZoneName())
                                .actualLocationId(actualLocationId)
                                .build();
                        ifEventQueueDtoList.add(dto);
                    }
                    else if(StringUtils.equals(TransportOrderType.RELOCATION.getValue(), transportJob.getTransportType())){
                        eventType = GALTransportStatus.INTERNAL_RELOCATION.name();
                        transactionCode = GALTransportStatus.INTERNAL_RELOCATION.getValue();
                        idocId = "";
                        orderId = "";
                        orderLineNumber = "";
                        orderType = transportJob.getTransportType();
                        IfEventQueueDto dto = IfEventQueueDto
                                .builder()
                                .transportJobName(transportJobName)
                                .messageName(messageName)
                                .eventType(eventType)
                                .transactionCode(transactionCode)
                                .carrierName(carrierName)
                                .idocId(idocId)
                                .orderId(orderId)
                                .orderLineNumber(orderLineNumber)
                                .orderType(orderType)
                                .errorText(errorText)
                                .actualWeight(vo.getActualWeight())
                                .actualZoneName(vo.getActualZoneName())
                                .actualLocationId(actualLocationId)
                                .build();
                        ifEventQueueDtoList.add(dto);
                    }
                }

            }
            else{
                throw new RuntimeException("Not Exists TransportJob");
            }
        }
        else{
            throw new RuntimeException("Not Exists TransportJob");
        }

        return ifEventQueueDtoList;
    }

    private List<IfEventQueueDto> handleCarrierLocationChanged(InsertEventQueueReportVo vo){
        List<IfEventQueueDto>  ifEventQueueDtoList = new ArrayList<>();
        String messageName = vo.getMessageName();
        PortDef portDef = vo.getPortDef();
        Port port = vo.getPort();
        String transportJobName =  vo.getTransportJobName();
        String eventType = "";
        String transactionCode ="";
        String carrierName = vo.getCarrierName(); // 어떠한 경우에도 공백이 없음
        String idocId = "";
        String orderId = "";
        String orderLineNumber = "";
        String orderType = "";
        String errorText = "";
        // actualLocationId : Rack Location or location on conveyor on System
        String actualLocationId = vo.getActualRackLocationId();

        // 반송 잡은 무조건 존재
        // 이 경우는 TransportOrder가 있을 수도 없을 수도 있음
        // TransportOrder가 없다면, 상위로 보고하지 않음
        if( ObjectUtils.isNotEmpty(portDef) ){

        }else{
            return ifEventQueueDtoList;
        }
        if (StringUtils.equals(DetailPortType.INBOUND.getValue(), portDef.getDetailPortType())) {
            // Inbound Station Occupied case
            // 106 report
            eventType = GALTransportStatus.STATION_OCCUPIED.name();
            transactionCode = GALTransportStatus.STATION_OCCUPIED.getValue();
            idocId = "";
            orderId = "";
            orderLineNumber = "";
            orderType = TransportOrderType.INBOUND.getValue();
        } else if (StringUtils.equals(DetailPortType.WORKSTATION.getValue(), portDef.getDetailPortType())) {
            // 반송잡이 있으면 해당 반송잡으로 아래보고
            // outbound case
            // 108 Outbound Arrival At workStation report
            // 90 outbound order Done report
            // 반송잡이 없다면,
            // 가장 최신 변경된 transportOrder 으로 108,90 보고
            TransportOrder transportOrder = null;
            if(StringUtils.isNotBlank(transportJobName)){
                Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
                if(optionalTransportJob.isPresent()){
                    TransportJob transportJob = optionalTransportJob.get();
                    Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                    if(optionalTransportOrder.isPresent()){
                        transportOrder = optionalTransportOrder.get();
                    }
                }
            }
            if( ObjectUtils.isEmpty(transportOrder)){
                List<String> transportStatus = new ArrayList<>();
                transportStatus.add(TransportOrderStatus.COMPLETED.getValue());
                List<TransportOrder> transportOrders = transportOrderRepository.findTransportOrderByCondition(
                        carrierName,
                        TransportOrderType.OUTBOUND.getValue(),
                        transportStatus);
                if(transportOrders.isEmpty()){
                    throw new RuntimeException("Not Exists TransportOrder");
                }
                transportOrder = transportOrders.get(0);
            }
            eventType = GALTransportStatus.ARRIVED_AT_WORK_STATION.name();
            transactionCode = GALTransportStatus.ARRIVED_AT_WORK_STATION.getValue();
            idocId = transportOrder.getIdocId().toString();
            orderId = transportOrder.getTransportOrderId();
            orderLineNumber = "";
            orderType = transportOrder.getTransportType();
        }
        else if(StringUtils.equals(DetailPortType.RACK_OUT_STAGE.getValue(), portDef.getDetailPortType())){
            // inbound case
            // outbound case
            // 109 Out Of Rack report
            // transportJobName exists
            TransportOrder transportOrder = null;
            if(StringUtils.isNotBlank(transportJobName)){
                Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
                if(optionalTransportJob.isPresent()){
                    TransportJob transportJob = optionalTransportJob.get();
                    Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                    if(optionalTransportOrder.isPresent()){
                        transportOrder = optionalTransportOrder.get();
                    }
                }
            }
            if(ObjectUtils.isEmpty(transportOrder)){
                List<String> transportStatus = new ArrayList<>();
                transportStatus.add(TransportOrderStatus.COMPLETED.getValue());
                List<TransportOrder> transportOrders = transportOrderRepository.findTransportOrderByCondition(
                        carrierName,
                        TransportOrderType.OUTBOUND.getValue(),
                        transportStatus);
                if(transportOrders.isEmpty()){
                    throw new RuntimeException("Not Exists TransportOrder");
                }
                transportOrder = transportOrders.get(0);
            }
            eventType = GALTransportStatus.OUT_OF_RACK.name();
            transactionCode = GALTransportStatus.OUT_OF_RACK.getValue();
            idocId = transportOrder.getIdocId().toString();
            orderId = transportOrder.getTransportOrderId();
            orderLineNumber = "";
            orderType = transportOrder.getTransportType();
        }
        else if(StringUtils.equals(DetailPortType.RACK_BOTH_STAGE.getValue(), portDef.getDetailPortType())){
            // inbound case
            // outbound case
            // 109 Out Of Rack report
            // transportJobName exists
            TransportOrder transportOrder = null;
            if(StringUtils.isNotBlank(transportJobName)){
                Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
                if(optionalTransportJob.isPresent()){
                    TransportJob transportJob = optionalTransportJob.get();
                    Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                    if(optionalTransportOrder.isPresent()){
                        transportOrder = optionalTransportOrder.get();
                    }
                }
            }
            if(ObjectUtils.isEmpty(transportOrder)){
                List<String> transportStatus = new ArrayList<>();
                transportStatus.add(TransportOrderStatus.COMPLETED.getValue());
                List<TransportOrder> transportOrders = transportOrderRepository.findTransportOrderByCondition(
                        carrierName,
                        TransportOrderType.OUTBOUND.getValue(),
                        transportStatus);
                if(transportOrders.isEmpty()){
                    throw new RuntimeException("Not Exists TransportOrder");
                }
                transportOrder = transportOrders.get(0);
            }
            eventType = GALTransportStatus.OUT_OF_RACK.name();
            transactionCode = GALTransportStatus.OUT_OF_RACK.getValue();
            idocId = transportOrder.getIdocId().toString();
            orderId = transportOrder.getTransportOrderId();
            orderLineNumber = "";
            orderType = transportOrder.getTransportType();
        }
        IfEventQueueDto dto = IfEventQueueDto
                .builder()
                .messageName(messageName)
                .eventType(eventType)
                .transactionCode(transactionCode)
                .carrierName(carrierName)
                .idocId(idocId)
                .orderId(orderId)
                .orderLineNumber(orderLineNumber)
                .orderType(orderType)
                .errorText(errorText)
                .actualWeight(vo.getActualWeight())
                .actualZoneName(vo.getActualZoneName())
                .actualLocationId(actualLocationId)
                .build();
        ifEventQueueDtoList.add(dto);
        return ifEventQueueDtoList;
    }

    private List<IfEventQueueDto> handleCarrierScanned(InsertEventQueueReportVo vo){
        List<IfEventQueueDto>  ifEventQueueDtoList = new ArrayList<>();
        String messageName = vo.getMessageName();
        PortDef portDef = vo.getPortDef();
        Port port = vo.getPort();
        String transportJobName =  vo.getTransportJobName();
        String eventType = "";
        String transactionCode ="";
        String carrierName = vo.getCarrierName(); // 어떠한 경우에도 공백이 없음
        String virtualCarrierName = vo.getVirtualCarrierName();
        String idocId = "";
        String orderId = "";
        String orderLineNumber = "";
        String orderType = "";
        String errorText = "";
        String galId = "";
        String actualWorkStationId = "";
        // actualLocationId : Rack Location or location on conveyor on System

        String actualLocationId = "";
        if( ObjectUtils.isNotEmpty(portDef)){
            actualLocationId = portDef.getLocationId();
            actualWorkStationId = portDef.getWorkCenterName();
        }
        // Inbound ContainerId is Scanned
        // 126 repot
        // transportJobName 은 존재
        TransportOrder transportOrder = null;
        if(StringUtils.isNotBlank(transportJobName)){
            Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
            if(optionalTransportJob.isPresent()){
                TransportJob transportJob = optionalTransportJob.get();
                Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                if(optionalTransportOrder.isPresent()){
                    transportOrder = optionalTransportOrder.get();
                }
            }
        }
        if( ObjectUtils.isEmpty(transportOrder)){
            List<String> transportStatus = new ArrayList<>();
            transportStatus.add(TransportOrderStatus.STARTED.getValue());
            List<TransportOrder> transportOrders = transportOrderRepository.findTransportOrderByCondition(
                    carrierName,
                    TransportOrderType.INBOUND.getValue(),
                    transportStatus);
            if(transportOrders.isEmpty()){
                throw new RuntimeException("Not Exists TransportOrder");
            }
            transportOrder = transportOrders.get(0);
        }
        eventType = GALTransportStatus.CARRIER_SCANNED.name();
        transactionCode = GALTransportStatus.CARRIER_SCANNED.getValue();
        idocId = transportOrder.getIdocId().toString();
        orderId = transportOrder.getTransportOrderId();
        orderLineNumber = "";
        orderType = transportOrder.getTransportType();
        galId =  transportOrder.getGalId();
        IfEventQueueDto dto = IfEventQueueDto
                .builder()
                .messageName(messageName)
                .eventType(eventType)
                .transactionCode(transactionCode)
                .carrierName(carrierName)
                .virtualCarrierName(virtualCarrierName)
                .galId(galId)
                .idocId(idocId)
                .orderId(orderId)
                .orderLineNumber(orderLineNumber)
                .orderType(orderType)
                .errorText(errorText)
                .actualWeight(vo.getActualWeight())
                .actualZoneName(vo.getActualZoneName())
                .actualLocationId(actualLocationId)
                .actualWorkStationId(actualWorkStationId)
                .build();
        ifEventQueueDtoList.add(dto);
        return ifEventQueueDtoList;
    }

    private List<IfEventQueueDto> handleUnLoadCompleted(InsertEventQueueReportVo vo){
        log.info("unloadCompleted start");
        List<IfEventQueueDto>  ifEventQueueDtoList = new ArrayList<>();
        String messageName = vo.getMessageName();
        PortDef portDef = vo.getPortDef();
        Port port = vo.getPort();
        String transportJobName =  vo.getTransportJobName();
        String eventType = "";
        String transactionCode ="";
        String carrierName = vo.getCarrierName();
        String idocId = "";
        String orderId = "";
        String orderLineNumber = "";
        String orderType = "";
        String errorText = "";
        String galId = "";
        // actualLocationId : Rack Location or location on conveyor on System
        String actualLocationId = vo.getActualRackLocationId();
        String actualWorkStationId = "";
        if( ObjectUtils.isNotEmpty(portDef) ){

        }else{
            return ifEventQueueDtoList;
        }
        if (StringUtils.equals(DetailPortType.INBOUND.getValue(), portDef.getDetailPortType())) {
            if(StringUtils.isBlank(transportJobName)){
                // INBOUND Port에서 사용자가 들어올렸을때
                eventType = GALTransportStatus.TAKE_OFF.name();
                transactionCode = GALTransportStatus.TAKE_OFF.getValue();
                actualWorkStationId = portDef.getWorkCenterName();
                actualLocationId = portDef.getPortName();
                IfEventQueueDto dto = IfEventQueueDto
                        .builder()
                        .messageName(messageName)
                        .eventType(eventType)
                        .transactionCode(transactionCode)
                        .carrierName(carrierName)
                        .idocId(idocId)
                        .orderId(orderId)
                        .galId(galId)
                        .orderLineNumber(orderLineNumber)
                        .orderType(orderType)
                        .errorText(errorText)
                        .actualWorkStationId(actualWorkStationId)
                        .actualWeight(vo.getActualWeight())
                        .actualZoneName(vo.getActualZoneName())
                        .actualLocationId(actualLocationId)
                        .build();
                ifEventQueueDtoList.add(dto);

                return ifEventQueueDtoList;
            }
            else{
                // Inbound Workstation empty
                // 105 repot
                // transportJobName 은 존재
                // 만일 주지 않더라도, inbound 가 시작된 가장 느린 carrier 를 기준으로 transportOrder find

                TransportOrder transportOrder = null;
                if(StringUtils.isNotBlank(transportJobName)){
                    Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
                    if(optionalTransportJob.isPresent()){
                        TransportJob transportJob = optionalTransportJob.get();
                        Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                        if(optionalTransportOrder.isPresent()){
                            transportOrder = optionalTransportOrder.get();
                        }
                    }
                }
                if( ObjectUtils.isEmpty(transportOrder) ){
                    List<String> transportStatus = new ArrayList<>();
                    transportStatus.add(TransportOrderStatus.STARTED.getValue());
                    List<TransportOrder> transportOrders = transportOrderRepository.findTransportOrderByCondition(
                            carrierName,
                            TransportOrderType.INBOUND.getValue(),
                            transportStatus);
                    if(transportOrders.isEmpty()){
                        throw new RuntimeException("Not Exists TransportOrder");
                    }
                    transportOrder = transportOrders.get(0);
                }
                eventType = GALTransportStatus.WORKSTATION_EMPTY.name();
                transactionCode = GALTransportStatus.WORKSTATION_EMPTY.getValue();
                idocId = transportOrder.getIdocId().toString();
                orderId = transportOrder.getTransportOrderId();
                orderLineNumber = "";
                orderType = TransportOrderType.INBOUND.getValue();
                actualWorkStationId = portDef.getWorkCenterName();
                galId = transportOrder.getGalId();
                IfEventQueueDto dto = IfEventQueueDto
                        .builder()
                        .messageName(messageName)
                        .eventType(eventType)
                        .transactionCode(transactionCode)
                        .carrierName(carrierName)
                        .idocId(idocId)
                        .galId(galId)
                        .orderId(orderId)
                        .orderLineNumber(orderLineNumber)
                        .orderType(orderType)
                        .errorText(errorText)
                        .actualWeight(vo.getActualWeight())
                        .actualZoneName(vo.getActualZoneName())
                        .actualLocationId(actualLocationId)
                        .actualWorkStationId(actualWorkStationId)
                        .build();
                ifEventQueueDtoList.add(dto);
                return ifEventQueueDtoList;
            }
        }
        else if(StringUtils.equals(DetailPortType.BOTH_WORKSTATION.getValue(), portDef.getDetailPortType())){
            if(StringUtils.isBlank(transportJobName)){
                // INBOUND Port에서 사용자가 들어올렸을때
                eventType = GALTransportStatus.TAKE_OFF.name();
                transactionCode = GALTransportStatus.TAKE_OFF.getValue();
                actualWorkStationId = portDef.getWorkCenterName();
                actualLocationId = portDef.getPortName();
                IfEventQueueDto dto = IfEventQueueDto
                        .builder()
                        .messageName(messageName)
                        .eventType(eventType)
                        .transactionCode(transactionCode)
                        .carrierName(carrierName)
                        .idocId(idocId)
                        .orderId(orderId)
                        .galId(galId)
                        .orderLineNumber(orderLineNumber)
                        .orderType(orderType)
                        .errorText(errorText)
                        .actualWorkStationId(actualWorkStationId)
                        .actualWeight(vo.getActualWeight())
                        .actualZoneName(vo.getActualZoneName())
                        .actualLocationId(actualLocationId)
                        .build();
                ifEventQueueDtoList.add(dto);

                return ifEventQueueDtoList;
            }
            else{
                // Inbound Workstation empty
                // 105 repot
                // transportJobName 은 존재
                // 만일 주지 않더라도, inbound 가 시작된 가장 느린 carrier 를 기준으로 transportOrder find

                TransportOrder transportOrder = null;
                if(StringUtils.isNotBlank(transportJobName)){
                    Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
                    if(optionalTransportJob.isPresent()){
                        TransportJob transportJob = optionalTransportJob.get();
                        Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                        if(optionalTransportOrder.isPresent()){
                            transportOrder = optionalTransportOrder.get();
                        }
                    }
                }
                if( ObjectUtils.isEmpty(transportOrder) ){
                    List<String> transportStatus = new ArrayList<>();
                    transportStatus.add(TransportOrderStatus.STARTED.getValue());
                    List<TransportOrder> transportOrders = transportOrderRepository.findTransportOrderByCondition(
                            carrierName,
                            TransportOrderType.INBOUND.getValue(),
                            transportStatus);
                    if(transportOrders.isEmpty()){
                        throw new RuntimeException("Not Exists TransportOrder");
                    }
                    transportOrder = transportOrders.get(0);
                }
                if(StringUtils.equals(TransportOrderStatus.CANCEL_COMPLETED.getValue(),transportOrder.getTransportStatus())){
                    return ifEventQueueDtoList;
                }
                else{
                    eventType = GALTransportStatus.WORKSTATION_EMPTY.name();
                    transactionCode = GALTransportStatus.WORKSTATION_EMPTY.getValue();
                    idocId = transportOrder.getIdocId().toString();
                    orderId = transportOrder.getTransportOrderId();
                    orderLineNumber = "";
                    orderType = TransportOrderType.INBOUND.getValue();
                    actualWorkStationId = portDef.getWorkCenterName();
                    galId = transportOrder.getGalId();
                    IfEventQueueDto dto = IfEventQueueDto
                            .builder()
                            .messageName(messageName)
                            .eventType(eventType)
                            .transactionCode(transactionCode)
                            .carrierName(carrierName)
                            .idocId(idocId)
                            .galId(galId)
                            .orderId(orderId)
                            .orderLineNumber(orderLineNumber)
                            .orderType(orderType)
                            .errorText(errorText)
                            .actualWeight(vo.getActualWeight())
                            .actualZoneName(vo.getActualZoneName())
                            .actualLocationId(actualLocationId)
                            .actualWorkStationId(actualWorkStationId)
                            .build();
                    ifEventQueueDtoList.add(dto);
                    return ifEventQueueDtoList;
                }
            }
        }
        else if (StringUtils.equals(DetailPortType.HORSESHOE_INBOUND.getValue(), portDef.getDetailPortType())) {
            // Inbound Workstation empty
            // 105 repot
            // transportJobName 은 존재
            // 만일 주지 않더라도, inbound 가 시작된 가장 느린 carrier 를 기준으로 transportOrder find

            TransportOrder transportOrder = null;
            if(StringUtils.isNotBlank(transportJobName)){
                Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
                if(optionalTransportJob.isPresent()){
                    TransportJob transportJob = optionalTransportJob.get();
                    Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                    if(optionalTransportOrder.isPresent()){
                        transportOrder = optionalTransportOrder.get();
                    }
                }
            }
            if( ObjectUtils.isEmpty(transportOrder) ){
                List<String> transportStatus = new ArrayList<>();
                transportStatus.add(TransportOrderStatus.STARTED.getValue());
                List<TransportOrder> transportOrders = transportOrderRepository.findTransportOrderByCondition(
                        carrierName,
                        TransportOrderType.INBOUND.getValue(),
                        transportStatus);
                if(transportOrders.isEmpty()){
                    throw new RuntimeException("Not Exists TransportOrder");
                }
                transportOrder = transportOrders.get(0);
            }
            eventType = GALTransportStatus.WORKSTATION_EMPTY.name();
            transactionCode = GALTransportStatus.WORKSTATION_EMPTY.getValue();
            idocId = transportOrder.getIdocId().toString();
            orderId = transportOrder.getTransportOrderId();
            orderLineNumber = "";
            orderType = TransportOrderType.INBOUND.getValue();
            actualWorkStationId = portDef.getWorkCenterName();
            galId = transportOrder.getGalId();
            IfEventQueueDto dto = IfEventQueueDto
                    .builder()
                    .messageName(messageName)
                    .eventType(eventType)
                    .transactionCode(transactionCode)
                    .carrierName(carrierName)
                    .idocId(idocId)
                    .galId(galId)
                    .orderId(orderId)
                    .orderLineNumber(orderLineNumber)
                    .orderType(orderType)
                    .errorText(errorText)
                    .actualWeight(vo.getActualWeight())
                    .actualZoneName(vo.getActualZoneName())
                    .actualLocationId(actualLocationId)
                    .actualWorkStationId(actualWorkStationId)
                    .build();
            ifEventQueueDtoList.add(dto);
            return ifEventQueueDtoList;
        }
        else if (
                StringUtils.equals(DetailPortType.RACK_OUT_STAGE.getValue(), portDef.getDetailPortType())
                 || StringUtils.equals(DetailPortType.RACK_BOTH_STAGE.getValue(), portDef.getDetailPortType())
        ) {
            // Out Of Rack
            // 109 repot
            // transportJobName 은 존재
            // TransportOrder Type 이 O ( outbound ) 인 경우에만 109 보고

//            TransportOrder transportOrder = null;
//            if(StringUtils.isNotBlank(transportJobName)){
//                Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
//                if(optionalTransportJob.isPresent()){
//                    TransportJob transportJob = optionalTransportJob.get();
//                    Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
//                    if(optionalTransportOrder.isPresent()){
//                        transportOrder = optionalTransportOrder.get();
//                    }
//                }
//            }
//            if( ObjectUtils.isEmpty(transportOrder) ){
//                // TODO: 아래의 STARTED, COMPLETED 이 부분 조금 더 테스트
//                List<String> transportStatus = new ArrayList<>();
//                transportStatus.add(TransportOrderStatus.STARTED.getValue());
//                transportStatus.add(TransportOrderStatus.COMPLETED.getValue());
//                List<TransportOrder> transportOrders = transportOrderRepository.findTransportOrderByCondition(
//                        carrierName,
//                        TransportOrderType.OUTBOUND.getValue(),
//                        transportStatus);
//                if(transportOrders.isEmpty()){
//                    throw new RuntimeException("Not Exists TransportOrder");
//                }
//                transportOrder = transportOrders.get(0);
//            }
//            if( StringUtils.equals( TransportOrderType.OUTBOUND.getValue(), transportOrder.getTransportType() ) ){
//                eventType = GALTransportStatus.OUT_OF_RACK.name();
//                transactionCode = GALTransportStatus.OUT_OF_RACK.getValue();
//                idocId = transportOrder.getIdocId().toString();
//                orderId = transportOrder.getTransportOrderId();
//                orderLineNumber = "";
//                orderType = TransportOrderType.OUTBOUND.getValue();
//                actualWorkStationId = portDef.getWorkCenterName();
//                galId = transportOrder.getGalId();
//                IfEventQueueDto dto = IfEventQueueDto
//                        .builder()
//                        .messageName(messageName)
//                        .eventType(eventType)
//                        .transactionCode(transactionCode)
//                        .carrierName(carrierName)
//                        .idocId(idocId)
//                        .galId(galId)
//                        .orderId(orderId)
//                        .orderLineNumber(orderLineNumber)
//                        .orderType(orderType)
//                        .errorText(errorText)
//                        .actualWeight(vo.getActualWeight())
//                        .actualZoneName(vo.getActualZoneName())
//                        .actualLocationId(actualLocationId)
//                        .actualWorkStationId(actualWorkStationId)
//                        .build();
//                ifEventQueueDtoList.add(dto);
//            }
            return ifEventQueueDtoList;
        }
        else if(StringUtils.equals(DetailPortType.HORSESHOE_WORKSTATION.getValue(), portDef.getDetailPortType())){
            // TODO: HorseShoe 관련해서 unloadCompleted 때 105 보고 하는지 확인
            // Inbound Workstation empty
            // 105 repot
            // transportJobName 은 존재
            // 만일 주지 않더라도, inbound 가 시작된 가장 느린 carrier 를 기준으로 transportOrder find
            log.info("unloadCompleted horseshoe start");
            TransportOrder transportOrder = null;
            if(StringUtils.isNotBlank(transportJobName)){
                Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
                if(optionalTransportJob.isPresent()){
                    TransportJob transportJob = optionalTransportJob.get();
                    Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                    if(optionalTransportOrder.isPresent()){
                        transportOrder = optionalTransportOrder.get();
                    }
                }
            }
            if( ObjectUtils.isEmpty(transportOrder) ){
                List<String> transportStatus = new ArrayList<>();
                transportStatus.add(TransportOrderStatus.REQUESTED.getValue());
                transportStatus.add(TransportOrderStatus.STARTED.getValue());
                List<TransportOrder> transportOrders = transportOrderRepository.findTransportOrderByCondition(
                        carrierName,
                        TransportOrderType.INBOUND.getValue(),
                        transportStatus);
                if(transportOrders.isEmpty()){
                    throw new RuntimeException("Not Exists TransportOrder");
                }
                transportOrder = transportOrders.get(0);
            }
            eventType = GALTransportStatus.WORKSTATION_EMPTY.name();
            transactionCode = GALTransportStatus.WORKSTATION_EMPTY.getValue();
            idocId = transportOrder.getIdocId().toString();
            orderId = transportOrder.getTransportOrderId();
            orderLineNumber = "";
            orderType = TransportOrderType.INBOUND.getValue();
            actualWorkStationId = portDef.getWorkCenterName();
            galId = transportOrder.getGalId();
            IfEventQueueDto dto = IfEventQueueDto
                    .builder()
                    .messageName(messageName)
                    .eventType(eventType)
                    .transactionCode(transactionCode)
                    .carrierName(carrierName)
                    .idocId(idocId)
                    .galId(galId)
                    .orderId(orderId)
                    .orderLineNumber(orderLineNumber)
                    .orderType(orderType)
                    .errorText(errorText)
                    .actualWeight(vo.getActualWeight())
                    .actualZoneName(vo.getActualZoneName())
                    .actualLocationId(actualLocationId)
                    .actualWorkStationId(actualWorkStationId)
                    .build();
            ifEventQueueDtoList.add(dto);
            return ifEventQueueDtoList;
        }
        else{
            return ifEventQueueDtoList;
        }
    }

    private List<IfEventQueueDto> handleLoadCompleted(InsertEventQueueReportVo vo){
        List<IfEventQueueDto>  ifEventQueueDtoList = new ArrayList<>();
        String messageName = vo.getMessageName();
        PortDef portDef = vo.getPortDef();
        Port port = vo.getPort();

        String transportJobName =  vo.getTransportJobName();
        String eventType = "";
        String transactionCode ="";
        String carrierName = vo.getCarrierName(); // 어떠한 경우에도 공백이 없음
        String idocId = "";
        String orderId = "";
        String galId ="";
        String orderLineNumber = "";
        String orderType = "";
        String errorText = "";
        String actualLocationId = vo.getActualRackLocationId();
        String actualWorkStationId = "";
        TransactionInfo tx = TransactionInfo.now(messageName,portDef.getEquipmentName()+ "-" + portDef.getPortName(),"");

        if( ObjectUtils.isNotEmpty(portDef)){
        }else{
            return ifEventQueueDtoList;
        }

        if (StringUtils.equals(DetailPortType.INBOUND.getValue(), portDef.getDetailPortType())
        ) {
            // Inbound Station Occupied case
            // 106 report
            eventType = GALTransportStatus.STATION_OCCUPIED.name();
            transactionCode = GALTransportStatus.STATION_OCCUPIED.getValue();
            idocId = "";
            orderId = "";
            orderLineNumber = "";
            orderType = TransportOrderType.INBOUND.getValue();
            actualLocationId = portDef.getLocationId();
            actualWorkStationId = portDef.getWorkCenterName();

            IfEventQueueDto dto = IfEventQueueDto
                    .builder()
                    .transportJobName(transportJobName)
                    .messageName(messageName)
                    .eventType(eventType)
                    .transactionCode(transactionCode)
                    .carrierName(carrierName)
                    .idocId(idocId)
                    .galId(galId)
                    .orderId(orderId)
                    .orderLineNumber(orderLineNumber)
                    .orderType(orderType)
                    .errorText(errorText)
                    .actualWeight(vo.getActualWeight())
                    .actualZoneName(vo.getActualZoneName())
                    .actualLocationId(actualLocationId)
                    .actualWorkStationId(actualWorkStationId)
                    .build();
            ifEventQueueDtoList.add(dto);
        }
        else if(StringUtils.equals(DetailPortType.BOTH_WORKSTATION.getValue(), portDef.getDetailPortType())){
            // 반송잡이 있으면 해당 반송잡으로 아래보고
            // outbound case
            // 108 Outbound Arrival At workStation report
            // 90 outbound order Done report
            // 반송잡이 없다면,
            // 가장 최신 변경된 transportOrder 으로 108,90 보고
            TransportOrder transportOrder = null;
            if(StringUtils.isNotBlank(transportJobName)){
                Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
                if(optionalTransportJob.isPresent()){
                    TransportJob transportJob = optionalTransportJob.get();
                    Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                    if(optionalTransportOrder.isPresent()){
                        transportOrder = optionalTransportOrder.get();
                    }
                }
            }
            if( ObjectUtils.isEmpty(transportOrder)){
                // Inbound Station Occupied case
                // 106 report
                eventType = GALTransportStatus.STATION_OCCUPIED.name();
                transactionCode = GALTransportStatus.STATION_OCCUPIED.getValue();
                idocId = "";
                orderId = "";
                orderLineNumber = "";
                orderType = TransportOrderType.INBOUND.getValue();
                actualLocationId = portDef.getLocationId();
                actualWorkStationId = portDef.getWorkCenterName();

                IfEventQueueDto dto = IfEventQueueDto
                        .builder()
                        .transportJobName(transportJobName)
                        .messageName(messageName)
                        .eventType(eventType)
                        .transactionCode(transactionCode)
                        .carrierName(carrierName)
                        .idocId(idocId)
                        .galId(galId)
                        .orderId(orderId)
                        .orderLineNumber(orderLineNumber)
                        .orderType(orderType)
                        .errorText(errorText)
                        .actualWeight(vo.getActualWeight())
                        .actualZoneName(vo.getActualZoneName())
                        .actualLocationId(actualLocationId)
                        .actualWorkStationId(actualWorkStationId)
                        .build();
                ifEventQueueDtoList.add(dto);
            }
            else {
                if(StringUtils.equals(TransportOrderType.OUTBOUND.getValue(), transportOrder.getTransportType())){
                    eventType = GALTransportStatus.ARRIVED_AT_WORK_STATION.name();
                    transactionCode = GALTransportStatus.ARRIVED_AT_WORK_STATION.getValue();
                    idocId = transportOrder.getIdocId().toString();
                    orderId = transportOrder.getTransportOrderId();
                    orderLineNumber = "";
                    orderType = transportOrder.getTransportType();
                    galId = transportOrder.getGalId();
                    actualLocationId = portDef.getLocationId();
                    actualWorkStationId = portDef.getWorkCenterName();

                    IfEventQueueDto dto = IfEventQueueDto
                            .builder()
                            .transportJobName(transportJobName)
                            .messageName(messageName)
                            .eventType(eventType)
                            .transactionCode(transactionCode)
                            .carrierName(carrierName)
                            .idocId(idocId)
                            .galId(galId)
                            .orderId(orderId)
                            .orderLineNumber(orderLineNumber)
                            .orderType(orderType)
                            .errorText(errorText)
                            .actualWeight(vo.getActualWeight())
                            .actualZoneName(vo.getActualZoneName())
                            .actualLocationId(actualLocationId)
                            .actualWorkStationId(actualWorkStationId)
                            .build();
                    ifEventQueueDtoList.add(dto);

                    eventType = GALTransportStatus.ORDER_DONE_OUTBOUND.name();
                    transactionCode = GALTransportStatus.ORDER_DONE_OUTBOUND.getValue();
                    idocId = transportOrder.getIdocId().toString();
                    orderId = transportOrder.getTransportOrderId();
                    orderLineNumber = "";
                    orderType = transportOrder.getTransportType();
                    galId = transportOrder.getGalId();
                    actualLocationId = portDef.getLocationId();
                    actualWorkStationId = portDef.getWorkCenterName();

                    IfEventQueueDto dto2 = IfEventQueueDto
                            .builder()
                            .transportJobName(transportJobName)
                            .messageName(messageName)
                            .eventType(eventType)
                            .transactionCode(transactionCode)
                            .carrierName(carrierName)
                            .idocId(idocId)
                            .galId(galId)
                            .orderId(orderId)
                            .orderLineNumber(orderLineNumber)
                            .orderType(orderType)
                            .errorText(errorText)
                            .actualWeight(vo.getActualWeight())
                            .actualZoneName(vo.getActualZoneName())
                            .actualLocationId(actualLocationId)
                            .actualWorkStationId(actualWorkStationId)
                            .build();
                    ifEventQueueDtoList.add(dto2);

                }
            }


        }
        else if (StringUtils.equals(DetailPortType.WORKSTATION.getValue(), portDef.getDetailPortType())) {
            // 반송잡이 있으면 해당 반송잡으로 아래보고
            // outbound case
            // 108 Outbound Arrival At workStation report
            // 90 outbound order Done report
            // 반송잡이 없다면,
            // 가장 최신 변경된 transportOrder 으로 108,90 보고
            TransportOrder transportOrder = null;
            if(StringUtils.isNotBlank(transportJobName)){
                Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
                if(optionalTransportJob.isPresent()){
                    TransportJob transportJob = optionalTransportJob.get();
                    Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                    if(optionalTransportOrder.isPresent()){
                        transportOrder = optionalTransportOrder.get();
                    }
                }
            }
            if( ObjectUtils.isEmpty(transportOrder)){
                List<String> transportStatus = new ArrayList<>();
                transportStatus.add(TransportOrderStatus.COMPLETED.getValue());
                List<TransportOrder> transportOrders = transportOrderRepository.findTransportOrderByCondition(
                        carrierName,
                        TransportOrderType.OUTBOUND.getValue(),
                        transportStatus);
                if(transportOrders.isEmpty()){
                    throw new RuntimeException("Not Exists TransportOrder");
                }
                transportOrder = transportOrders.get(0);
            }

            if(StringUtils.equals(TransportOrderType.OUTBOUND.getValue(), transportOrder.getTransportType())){
                eventType = GALTransportStatus.ARRIVED_AT_WORK_STATION.name();
                transactionCode = GALTransportStatus.ARRIVED_AT_WORK_STATION.getValue();
                idocId = transportOrder.getIdocId().toString();
                orderId = transportOrder.getTransportOrderId();
                orderLineNumber = "";
                orderType = transportOrder.getTransportType();
                galId = transportOrder.getGalId();
                actualLocationId = portDef.getLocationId();
                actualWorkStationId = portDef.getWorkCenterName();

                IfEventQueueDto dto = IfEventQueueDto
                        .builder()
                        .transportJobName(transportJobName)
                        .messageName(messageName)
                        .eventType(eventType)
                        .transactionCode(transactionCode)
                        .carrierName(carrierName)
                        .idocId(idocId)
                        .galId(galId)
                        .orderId(orderId)
                        .orderLineNumber(orderLineNumber)
                        .orderType(orderType)
                        .errorText(errorText)
                        .actualWeight(vo.getActualWeight())
                        .actualZoneName(vo.getActualZoneName())
                        .actualLocationId(actualLocationId)
                        .actualWorkStationId(actualWorkStationId)
                        .build();
                ifEventQueueDtoList.add(dto);

                eventType = GALTransportStatus.ORDER_DONE_OUTBOUND.name();
                transactionCode = GALTransportStatus.ORDER_DONE_OUTBOUND.getValue();
                idocId = transportOrder.getIdocId().toString();
                orderId = transportOrder.getTransportOrderId();
                orderLineNumber = "";
                orderType = transportOrder.getTransportType();
                galId = transportOrder.getGalId();
                actualLocationId = portDef.getLocationId();
                actualWorkStationId = portDef.getWorkCenterName();

                IfEventQueueDto dto2 = IfEventQueueDto
                        .builder()
                        .transportJobName(transportJobName)
                        .messageName(messageName)
                        .eventType(eventType)
                        .transactionCode(transactionCode)
                        .carrierName(carrierName)
                        .idocId(idocId)
                        .galId(galId)
                        .orderId(orderId)
                        .orderLineNumber(orderLineNumber)
                        .orderType(orderType)
                        .errorText(errorText)
                        .actualWeight(vo.getActualWeight())
                        .actualZoneName(vo.getActualZoneName())
                        .actualLocationId(actualLocationId)
                        .actualWorkStationId(actualWorkStationId)
                        .build();
                ifEventQueueDtoList.add(dto2);

            }
        }
        else if(
                StringUtils.equals(DetailPortType.RACK_OUT_STAGE.getValue(), portDef.getDetailPortType())
                || StringUtils.equals(DetailPortType.RACK_BOTH_STAGE.getValue(), portDef.getDetailPortType())
        ){
            // Out Of Rack
            // 109 repot
            // transportJobName 은 존재
            // TransportOrder Type 이 O ( outbound ) 인 경우에만 109 보고

            TransportOrder transportOrder = null;
            if(StringUtils.isNotBlank(transportJobName)){
                Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
                if(optionalTransportJob.isPresent()){
                    TransportJob transportJob = optionalTransportJob.get();
                    Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                    if(optionalTransportOrder.isPresent()){
                        transportOrder = optionalTransportOrder.get();
                    }
                }
            }
            if( ObjectUtils.isEmpty(transportOrder) ){
                List<String> transportStatus = new ArrayList<>();
                transportStatus.add(TransportOrderStatus.STARTED.getValue());
                transportStatus.add(TransportOrderStatus.COMPLETED.getValue());
                List<TransportOrder> transportOrders = transportOrderRepository.findTransportOrderByCondition(
                        carrierName,
                        TransportOrderType.OUTBOUND.getValue(),
                        transportStatus);
                if(transportOrders.isEmpty()){
                    throw new RuntimeException("Not Exists TransportOrder");
                }
                transportOrder = transportOrders.get(0);
            }
            if( StringUtils.equals( TransportOrderType.OUTBOUND.getValue(), transportOrder.getTransportType() ) ){
                eventType = GALTransportStatus.OUT_OF_RACK.name();
                transactionCode = GALTransportStatus.OUT_OF_RACK.getValue();
                idocId = transportOrder.getIdocId().toString();
                orderId = transportOrder.getTransportOrderId();
                orderLineNumber = "";
                orderType = TransportOrderType.OUTBOUND.getValue();
                actualWorkStationId = portDef.getWorkCenterName();
                galId = transportOrder.getGalId();
                actualLocationId = portDef.getPortName();
                IfEventQueueDto dto = IfEventQueueDto
                        .builder()
                        .messageName(messageName)
                        .eventType(eventType)
                        .transactionCode(transactionCode)
                        .carrierName(carrierName)
                        .idocId(idocId)
                        .galId(galId)
                        .orderId(orderId)
                        .orderLineNumber(orderLineNumber)
                        .orderType(orderType)
                        .errorText(errorText)
                        .actualWeight(vo.getActualWeight())
                        .actualZoneName(vo.getActualZoneName())
                        .actualLocationId(actualLocationId)
                        .actualWorkStationId(actualWorkStationId)
                        .build();
                ifEventQueueDtoList.add(dto);
            }
            return ifEventQueueDtoList;
        }
        else if(StringUtils.equals(DetailPortType.RACK_IN_STAGE.getValue(), portDef.getDetailPortType())){
            return null;
        }
        else if(StringUtils.equals(DetailPortType.HORSESHOE_WORKSTATION.getValue(), portDef.getDetailPortType())){

            // 반송잡이 있으면 해당 반송잡으로 아래보고
            // outbound case
            // 108 Outbound Arrival At workStation report
            // 90 outbound order Done report
            // 반송잡이 없다면,
            // 가장 최신 변경된 transportOrder 으로 108,90 보고
            TransportOrder transportOrder = null;
            if(StringUtils.isNotBlank(transportJobName)){
                Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
                if(optionalTransportJob.isPresent()){
                    TransportJob transportJob = optionalTransportJob.get();
                    Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                    if(optionalTransportOrder.isPresent()){
                        transportOrder = optionalTransportOrder.get();
                    }
                }
            }
            if( ObjectUtils.isEmpty(transportOrder)){
                List<String> transportStatus = new ArrayList<>();
                transportStatus.add(TransportOrderStatus.COMPLETED.getValue());
                List<TransportOrder> transportOrders = transportOrderRepository.findTransportOrderByCondition(
                        carrierName,
                        TransportOrderType.OUTBOUND.getValue(),
                        transportStatus);
                if(transportOrders.isEmpty()){
                    throw new RuntimeException("Not Exists TransportOrder");
                }
                transportOrder = transportOrders.get(0);
            }

            if(StringUtils.equals(TransportOrderStatus.CLOSED.getValue(),transportOrder.getTransportStatus())){
                throw new RuntimeException("already reported");
            }

            if(StringUtils.equals(TransportOrderType.OUTBOUND.getValue(), transportOrder.getTransportType())){
                eventType = GALTransportStatus.ARRIVED_AT_WORK_STATION.name();
                transactionCode = GALTransportStatus.ARRIVED_AT_WORK_STATION.getValue();
                idocId = transportOrder.getIdocId().toString();
                orderId = transportOrder.getTransportOrderId();
                orderLineNumber = "";
                orderType = transportOrder.getTransportType();
                galId = transportOrder.getGalId();
                actualLocationId = portDef.getLocationId();
                actualWorkStationId = portDef.getWorkCenterName();

                IfEventQueueDto dto = IfEventQueueDto
                        .builder()
                        .transportJobName(transportJobName)
                        .messageName(messageName)
                        .eventType(eventType)
                        .transactionCode(transactionCode)
                        .carrierName(carrierName)
                        .idocId(idocId)
                        .galId(galId)
                        .orderId(orderId)
                        .orderLineNumber(orderLineNumber)
                        .orderType(orderType)
                        .errorText(errorText)
                        .actualWeight(vo.getActualWeight())
                        .actualZoneName(vo.getActualZoneName())
                        .actualLocationId(actualLocationId)
                        .actualWorkStationId(actualWorkStationId)
                        .build();
                ifEventQueueDtoList.add(dto);

                eventType = GALTransportStatus.ORDER_DONE_OUTBOUND.name();
                transactionCode = GALTransportStatus.ORDER_DONE_OUTBOUND.getValue();
                idocId = transportOrder.getIdocId().toString();
                orderId = transportOrder.getTransportOrderId();
                orderLineNumber = "";
                orderType = transportOrder.getTransportType();
                galId = transportOrder.getGalId();
                actualLocationId = portDef.getLocationId();
                actualWorkStationId = portDef.getWorkCenterName();

                IfEventQueueDto dto2 = IfEventQueueDto
                        .builder()
                        .transportJobName(transportJobName)
                        .messageName(messageName)
                        .eventType(eventType)
                        .transactionCode(transactionCode)
                        .carrierName(carrierName)
                        .idocId(idocId)
                        .galId(galId)
                        .orderId(orderId)
                        .orderLineNumber(orderLineNumber)
                        .orderType(orderType)
                        .errorText(errorText)
                        .actualWeight(vo.getActualWeight())
                        .actualZoneName(vo.getActualZoneName())
                        .actualLocationId(actualLocationId)
                        .actualWorkStationId(actualWorkStationId)
                        .build();
                ifEventQueueDtoList.add(dto2);

                TransportOrderStatusChangeCommand completedCommand =
                        TransportOrderStatusChangeCommand
                                .builder()
                                .transactionInfo(tx)
                                .build();
                transportOrder.closed(completedCommand);
                transportOrder = transportOrderRepository.save(transportOrder);
                TransportOrderHistoryEntity transportOrderHistoryEntity = transportOrderMapper.toHistoryEntity(transportOrder);
                historyService.saveHistory(transportOrderHistoryEntity);
            }
        }
        else if(StringUtils.equals(DetailPortType.HORSESHOE_INBOUND.getValue(), portDef.getDetailPortType())){
            // 반송잡이 있으면 해당 반송잡으로 아래보고
            // outbound case
            // 108 Outbound Arrival At workStation report
            // 90 outbound order Done report
            // 반송잡이 없다면,
            // 가장 최신 변경된 transportOrder 으로 108,90 보고
            TransportOrder transportOrder = null;
            if(StringUtils.isNotBlank(transportJobName)){
                Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
                if(optionalTransportJob.isPresent()){
                    TransportJob transportJob = optionalTransportJob.get();
                    Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                    if(optionalTransportOrder.isPresent()){
                        transportOrder = optionalTransportOrder.get();
                    }
                }
            }
            if( ObjectUtils.isEmpty(transportOrder)){
                List<String> transportStatus = new ArrayList<>();
                transportStatus.add(TransportOrderStatus.COMPLETED.getValue());
                List<TransportOrder> transportOrders = transportOrderRepository.findTransportOrderByCondition(
                        carrierName,
                        TransportOrderType.OUTBOUND.getValue(),
                        transportStatus);
                if(transportOrders.isEmpty()){
                    throw new RuntimeException("Not Exists TransportOrder");
                }
                transportOrder = transportOrders.get(0);
            }

            if(StringUtils.equals(TransportOrderStatus.CLOSED.getValue(),transportOrder.getTransportStatus())){
                throw new RuntimeException("already reported");
            }

            if(StringUtils.equals(TransportOrderType.OUTBOUND.getValue(), transportOrder.getTransportType())){
                eventType = GALTransportStatus.ARRIVED_AT_WORK_STATION.name();
                transactionCode = GALTransportStatus.ARRIVED_AT_WORK_STATION.getValue();
                idocId = transportOrder.getIdocId().toString();
                orderId = transportOrder.getTransportOrderId();
                orderLineNumber = "";
                orderType = transportOrder.getTransportType();
                galId = transportOrder.getGalId();
                actualLocationId = portDef.getLocationId();
                actualWorkStationId = portDef.getWorkCenterName();

                IfEventQueueDto dto = IfEventQueueDto
                        .builder()
                        .transportJobName(transportJobName)
                        .messageName(messageName)
                        .eventType(eventType)
                        .transactionCode(transactionCode)
                        .carrierName(carrierName)
                        .idocId(idocId)
                        .galId(galId)
                        .orderId(orderId)
                        .orderLineNumber(orderLineNumber)
                        .orderType(orderType)
                        .errorText(errorText)
                        .actualWeight(vo.getActualWeight())
                        .actualZoneName(vo.getActualZoneName())
                        .actualLocationId(actualLocationId)
                        .actualWorkStationId(actualWorkStationId)
                        .build();
                ifEventQueueDtoList.add(dto);

                eventType = GALTransportStatus.ORDER_DONE_OUTBOUND.name();
                transactionCode = GALTransportStatus.ORDER_DONE_OUTBOUND.getValue();
                idocId = transportOrder.getIdocId().toString();
                orderId = transportOrder.getTransportOrderId();
                orderLineNumber = "";
                orderType = transportOrder.getTransportType();
                galId = transportOrder.getGalId();
                actualLocationId = portDef.getLocationId();
                actualWorkStationId = portDef.getWorkCenterName();

                IfEventQueueDto dto2 = IfEventQueueDto
                        .builder()
                        .transportJobName(transportJobName)
                        .messageName(messageName)
                        .eventType(eventType)
                        .transactionCode(transactionCode)
                        .carrierName(carrierName)
                        .idocId(idocId)
                        .galId(galId)
                        .orderId(orderId)
                        .orderLineNumber(orderLineNumber)
                        .orderType(orderType)
                        .errorText(errorText)
                        .actualWeight(vo.getActualWeight())
                        .actualZoneName(vo.getActualZoneName())
                        .actualLocationId(actualLocationId)
                        .actualWorkStationId(actualWorkStationId)
                        .build();
                ifEventQueueDtoList.add(dto2);

                TransportOrderStatusChangeCommand completedCommand =
                        TransportOrderStatusChangeCommand
                                .builder()
                                .transactionInfo(tx)
                                .build();
                transportOrder.closed(completedCommand);
                transportOrder = transportOrderRepository.save(transportOrder);
                TransportOrderHistoryEntity transportOrderHistoryEntity = transportOrderMapper.toHistoryEntity(transportOrder);
                historyService.saveHistory(transportOrderHistoryEntity);
            }
        }
        else if(StringUtils.equals(DetailPortType.TUNNEL.getValue(), portDef.getDetailPortType())){
            if(StringUtils.equals(PortType.INPUT.getValue(),portDef.getPortType())){
                // Out Of Rack
                // 109 repot
                // transportJobName 은 존재

                TransportOrder transportOrder = null;
                if(StringUtils.isNotBlank(transportJobName)){
                    Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
                    if(optionalTransportJob.isPresent()){
                        TransportJob transportJob = optionalTransportJob.get();
                        Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                        if(optionalTransportOrder.isPresent()){
                            transportOrder = optionalTransportOrder.get();
                        }
                    }
                }

                eventType = GALTransportStatus.OUT_OF_RACK.name();
                transactionCode = GALTransportStatus.OUT_OF_RACK.getValue();
                idocId = transportOrder.getIdocId().toString();
                orderId = transportOrder.getTransportOrderId();
                orderLineNumber = "";
                orderType = transportOrder.getTransportType();
                actualLocationId = portDef.getLocationId();
                actualWorkStationId = portDef.getWorkCenterName();

                galId = transportOrder.getGalId();
                IfEventQueueDto dto = IfEventQueueDto
                        .builder()
                        .messageName(messageName)
                        .eventType(eventType)
                        .transactionCode(transactionCode)
                        .carrierName(carrierName)
                        .idocId(idocId)
                        .galId(galId)
                        .orderId(orderId)
                        .orderLineNumber(orderLineNumber)
                        .orderType(orderType)
                        .errorText(errorText)
                        .actualWeight(vo.getActualWeight())
                        .actualZoneName(vo.getActualZoneName())
                        .actualLocationId(actualLocationId)
                        .actualWorkStationId(actualWorkStationId)
                        .build();
                ifEventQueueDtoList.add(dto);
            }

        }
        else if(
                StringUtils.equals(DetailPortType.RACK_OUT_WORKSTATION.getValue(), portDef.getDetailPortType())
                || StringUtils.equals(DetailPortType.RACK_BOTH_WORKSTATION.getValue(), portDef.getDetailPortType())
        ){
            // Out Of Rack
            // 109 repot
            // transportJobName 은 존재
            // TransportOrder Type 이 O ( outbound ) 인 경우에만 109 보고
            // 108 , 90 REPORT

            TransportOrder transportOrder = null;
            if(StringUtils.isNotBlank(transportJobName)){
                Optional<TransportJob> optionalTransportJob = transportJobRepository.findByTransportJobName(transportJobName);
                if(optionalTransportJob.isPresent()){
                    TransportJob transportJob = optionalTransportJob.get();
                    Optional<TransportOrder> optionalTransportOrder = transportOrderRepository.findByTransportOrderId(transportJob.getOrderId());
                    if(optionalTransportOrder.isPresent()){
                        transportOrder = optionalTransportOrder.get();
                    }
                }
            }
            if( ObjectUtils.isEmpty(transportOrder) ){
                List<String> transportStatus = new ArrayList<>();
                transportStatus.add(TransportOrderStatus.STARTED.getValue());
                transportStatus.add(TransportOrderStatus.COMPLETED.getValue());
                List<TransportOrder> transportOrders = transportOrderRepository.findTransportOrderByCondition(
                        carrierName,
                        TransportOrderType.OUTBOUND.getValue(),
                        transportStatus);
                if(transportOrders.isEmpty()){
                    throw new RuntimeException("Not Exists TransportOrder");
                }
                transportOrder = transportOrders.get(0);
            }
            if( StringUtils.equals( TransportOrderType.OUTBOUND.getValue(), transportOrder.getTransportType() ) ){
                eventType = GALTransportStatus.OUT_OF_RACK.name();
                transactionCode = GALTransportStatus.OUT_OF_RACK.getValue();
                idocId = transportOrder.getIdocId().toString();
                orderId = transportOrder.getTransportOrderId();
                orderLineNumber = "";
                orderType = TransportOrderType.OUTBOUND.getValue();
                actualWorkStationId = portDef.getWorkCenterName();
                galId = transportOrder.getGalId();
                actualLocationId = portDef.getPortName();
                IfEventQueueDto dto = IfEventQueueDto
                        .builder()
                        .messageName(messageName)
                        .eventType(eventType)
                        .transactionCode(transactionCode)
                        .carrierName(carrierName)
                        .idocId(idocId)
                        .galId(galId)
                        .orderId(orderId)
                        .orderLineNumber(orderLineNumber)
                        .orderType(orderType)
                        .errorText(errorText)
                        .actualWeight(vo.getActualWeight())
                        .actualZoneName(vo.getActualZoneName())
                        .actualLocationId(actualLocationId)
                        .actualWorkStationId(actualWorkStationId)
                        .build();
                ifEventQueueDtoList.add(dto);

                eventType = GALTransportStatus.ARRIVED_AT_WORK_STATION.name();
                transactionCode = GALTransportStatus.ARRIVED_AT_WORK_STATION.getValue();
                idocId = transportOrder.getIdocId().toString();
                orderId = transportOrder.getTransportOrderId();
                orderLineNumber = "";
                orderType = transportOrder.getTransportType();
                galId = transportOrder.getGalId();
                actualLocationId = portDef.getLocationId();
                actualWorkStationId = portDef.getWorkCenterName();

                IfEventQueueDto dto2 = IfEventQueueDto
                        .builder()
                        .transportJobName(transportJobName)
                        .messageName(messageName)
                        .eventType(eventType)
                        .transactionCode(transactionCode)
                        .carrierName(carrierName)
                        .idocId(idocId)
                        .galId(galId)
                        .orderId(orderId)
                        .orderLineNumber(orderLineNumber)
                        .orderType(orderType)
                        .errorText(errorText)
                        .actualWeight(vo.getActualWeight())
                        .actualZoneName(vo.getActualZoneName())
                        .actualLocationId(actualLocationId)
                        .actualWorkStationId(actualWorkStationId)
                        .build();
                ifEventQueueDtoList.add(dto2);

                eventType = GALTransportStatus.ORDER_DONE_OUTBOUND.name();
                transactionCode = GALTransportStatus.ORDER_DONE_OUTBOUND.getValue();
                idocId = transportOrder.getIdocId().toString();
                orderId = transportOrder.getTransportOrderId();
                orderLineNumber = "";
                orderType = transportOrder.getTransportType();
                galId = transportOrder.getGalId();
                actualLocationId = portDef.getLocationId();
                actualWorkStationId = portDef.getWorkCenterName();

                IfEventQueueDto dto3 = IfEventQueueDto
                        .builder()
                        .transportJobName(transportJobName)
                        .messageName(messageName)
                        .eventType(eventType)
                        .transactionCode(transactionCode)
                        .carrierName(carrierName)
                        .idocId(idocId)
                        .galId(galId)
                        .orderId(orderId)
                        .orderLineNumber(orderLineNumber)
                        .orderType(orderType)
                        .errorText(errorText)
                        .actualWeight(vo.getActualWeight())
                        .actualZoneName(vo.getActualZoneName())
                        .actualLocationId(actualLocationId)
                        .actualWorkStationId(actualWorkStationId)
                        .build();
                ifEventQueueDtoList.add(dto3);
            }
            return ifEventQueueDtoList;
        }
        else{
            return null;
        }

        return  ifEventQueueDtoList;
    }
}
