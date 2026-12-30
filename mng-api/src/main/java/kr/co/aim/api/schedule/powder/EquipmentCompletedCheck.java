package kr.co.aim.api.schedule.powder;

import com.fasterxml.jackson.databind.ObjectMapper;
import kr.co.aim.common.Utils.FormatUtils;
import kr.co.aim.common.Utils.JsonUtils;
import kr.co.aim.common.enums.MessageList;
import kr.co.aim.common.enums.ResultCode;
import kr.co.aim.common.enums.SystemName;
import kr.co.aim.common.format.EquipmentCompletedCheckBody;
import kr.co.aim.common.format.request.BaseMessage;
import kr.co.aim.domain.model.Equipment;
import kr.co.aim.domain.repository.EquipmentRepository;
import kr.co.aim.infra.config.RabbitConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
@Profile({"scheduler"})
@ConditionalOnProperty(name = "factory.type", havingValue = "powder")
public class EquipmentCompletedCheck {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final EquipmentRepository equipmentRepository;
    private final JsonUtils jsonUtils;

    /*
     * 1) readyToLoad 인 PortList 조회
     *
     * 2) PEX로 LoadRequest 메시지 전송
     *
     * */
    @Scheduled(fixedDelay = 5000) // 60초마다 실행
    @SchedulerLock(name = "equipmentCompletedCheck",
            lockAtMostFor = "PT2M",     // 작업 최장 소요시간 + 버퍼
            lockAtLeastFor = "PT5S")    // 최소 간격(선택)
    public void equipmentCompletedCheck() {

        List<Equipment> equipmentList = equipmentRepository.findAll();
        if(CollectionUtils.isNotEmpty(equipmentList)){
            for(Equipment equipment : equipmentList){
                String transactionId = FormatUtils.generateTransactionId();
                BaseMessage<EquipmentCompletedCheckBody> request = new BaseMessage<>();

                request.setMessageName(MessageList.EQUIPMENT_COMPLETED_CHECK.getMessageName());
                request.setTransactionId(transactionId);
                request.setMessageFrom(SystemName.MNG.getValue());
                request.setMessageOwner(SystemName.MNG.getValue());
                request.setMessageTo(SystemName.MNG.getValue());
                request.setEventTime(transactionId);
                request.setResultMessage("");
                request.setResultCode(ResultCode.OK.getValue());
                EquipmentCompletedCheckBody body = EquipmentCompletedCheckBody.builder()
                        .equipmentName(equipment.getEquipmentName())
                        .build();
                request.setBody(body);

                jsonUtils.writePrettyJson(request);
                rabbitTemplate.convertAndSend(
                        RabbitConfig.EXCHANGE_PEX,
                        RabbitConfig.ROUTING_PEX,
                        request );
            }
        }
    }
}