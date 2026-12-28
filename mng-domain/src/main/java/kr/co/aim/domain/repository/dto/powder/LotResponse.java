package kr.co.aim.domain.repository.dto.powder;

import io.swagger.v3.oas.annotations.media.Schema;
import kr.co.aim.domain.model.Carrier;
import kr.co.aim.domain.model.Lot;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "LOT + CARRIER 통합 조회 응답 DTO")
public class LotResponse {

    // 1. Lot 기본 필드
    @Schema(description = "고유 ID (TSID 문자열)", example = "877810665130787535")
    private String id;

    @Schema(description = "LOT명", example = "LOT-001")
    private String lotName;

    @Schema(description = "캐리어명", example = "CAR-001")
    private String carrierName;

    @Schema(description = "이전 캐리어명", example = "CAR-000")
    private String oldCarrierName;

    @Schema(description = "제품 정의명", example = "PART-001")
    private String productDefName;

    @Schema(description = "LOT 그룹 ID (TSID 문자열)", example = "877810665130787300")
    private String lotGroupId;

    @Schema(description = "LOT 그룹명", example = "LOT_GRP_01")
    private String lotGroupName;

    @Schema(description = "오더 ID", example = "ORD-2026-0001")
    private String orderId;

    @Schema(description = "오더 라인 번호", example = "1")
    private String orderLineNumber;

    @Schema(description = "생산 오더 ID (TSID 문자열)", example = "877810665130787100")
    private String productionOrderId;

    @Schema(description = "순번", example = "1")
    private Integer seq;

    @Schema(description = "LOT 상태", example = "ACTIVE")
    private String lotStatus;

    @Schema(description = "생산 상태", example = "WAIT")
    private String productionStatus;

    @Schema(description = "공정 상태", example = "WAIT")
    private String processStatus;

    @Schema(description = "LOT 수량", example = "100.00")
    private BigDecimal quantity;

    @Schema(description = "LOT GAL 수량", example = "100.00")
    private BigDecimal galQuantity;

    @Schema(description = "MNG 키 (TSID 문자열)", example = "877810665130787200")
    private String mngKey;

    @Schema(description = "생성 일시", example = "2026-12-21T09:00:00")
    private LocalDateTime createTime;

    @Schema(description = "납기 일시", example = "2026-12-25T18:00:00")
    private LocalDateTime dueDate;

    @Schema(description = "검증 일시", example = "2026-12-11T09:00:00")
    private LocalDateTime validationTime;

    @Schema(description = "작업 시작 일시", example = "2026-12-11T09:10:00")
    private LocalDateTime jobStartTime;

    @Schema(description = "작업 종료 일시", example = "2026-12-11T10:00:00")
    private LocalDateTime jobEndTime;

    @Schema(description = "MANTI 요청 상태", example = "COMPLETED")
    private String mantiRequestState;

    @Schema(description = "MANTI 요청 일시", example = "2026-12-11T09:01:00")
    private LocalDateTime mantiRequestTime;

    @Schema(description = "MANTI 응답 일시", example = "2026-12-11T09:02:00")
    private LocalDateTime mantiReplyTime;

    @Schema(description = "RRN 요청 상태", example = "COMPLETED")
    private String rrnRequestState;

    @Schema(description = "RRN 요청 일시", example = "2026-12-11T10:01:00")
    private LocalDateTime rrnRequestTime;

    @Schema(description = "RRN 응답 일시", example = "2026-12-11T10:02:00")
    private LocalDateTime rrnReplyTime;

    @Schema(description = "다음 설비명", example = "EQP-02")
    private String nextEquipmentName;

    @Schema(description = "LOT 보류 상태", example = "NOT_ON_HOLD")
    private String holdState;

    @Schema(description = "LOT 사유 코드", example = "NONE")
    private String reasonCode;

    @Schema(description = "이벤트명", example = "LotCreated")
    private String eventName;

    @Schema(description = "이벤트 일시", example = "2026-12-11T09:00:00")
    private LocalDateTime eventTime;

    @Schema(description = "이벤트 작업자", example = "SYSTEM")
    private String eventUser;

    @Schema(description = "이벤트 코멘트", example = "Created")
    private String eventComment;

    // 2. Carrier 조인 필드 (LEFT JOIN — 미매칭 시 null)
    @Schema(description = "캐리어 고유 ID (TSID 문자열, 미매칭 시 null)", example = "877810665130787999")
    private String carrierId;

    @Schema(description = "캐리어 정의명", example = "CARRIER_DEF_01")
    private String carrierDefName;

    @Schema(description = "캐리어 상태", example = "IN_USE")
    private String carrierState;

    @Schema(description = "현재 캐리어가 위치한 설비명", example = "EQP-01")
    private String equipmentName;

    @Schema(description = "현재 캐리어가 위치한 포트명", example = "PORT-01")
    private String portName;

    @Schema(description = "현재 캐리어가 위치한 존명", example = "ZONE-01")
    private String zoneName;

    @Schema(description = "위치 유형명", example = "PORT")
    private String positionTypeName;

    @Schema(description = "위치명", example = "POS-01")
    private String positionName;

    @Schema(description = "캐리어 용량", example = "10")
    private Integer capacity;

    @Schema(description = "세정 상태", example = "CLEAN")
    private String cleanState;

    @Schema(description = "반송 상태", example = "IDLE")
    private String transportState;

    @Schema(description = "반송 작업 ID", example = "TJ-001")
    private String transportJobId;

    @Schema(description = "캐리어 보류 상태", example = "NOT_ON_HOLD")
    private String carrierHoldState;

    @Schema(description = "캐리어 사유 코드", example = "NONE")
    private String carrierReasonCode;

    @Schema(description = "캐리어 사용 상태", example = "ACTIVE")
    private String useState;

    @Schema(description = "사용 횟수", example = "5")
    private Integer useCount;

    @Schema(description = "세정 주기당 사용 횟수", example = "2")
    private Integer useCountPerClean;

    @Schema(description = "세정 횟수", example = "3")
    private Integer cleanCount;

    @Schema(description = "캐리어 적재 수량", example = "100.00")
    private BigDecimal carrierQuantity;

    @Schema(description = "캐리어 GAL 수량", example = "100.00")
    private BigDecimal carrierGalQuantity;

    @Schema(description = "최종 세정 일시", example = "2026-12-10T08:00:00")
    private LocalDateTime lastCleanTime;

    @Schema(description = "캐리어 생성 일시", example = "2026-12-01T09:00:00")
    private LocalDateTime carrierCreateTime;

    @Schema(description = "입고 일시", example = "2026-12-11T08:30:00")
    private LocalDateTime inboundTime;

    @Schema(description = "출고 일시", example = "2026-12-11T10:30:00")
    private LocalDateTime outboundTime;

    @Schema(description = "컨테이너 유형", example = "FIBC")
    private String containerType;

    public static LotResponse fromLotAndCarrier(Lot lot, Carrier carrier) {
        if (lot == null) {
            return null;
        }
        LotResponseBuilder builder = LotResponse.builder()
                .id(lot.getId() != null ? String.valueOf(lot.getId()) : null)
                .lotName(lot.getLotName())
                .carrierName(lot.getCarrierName())
                .oldCarrierName(lot.getOldCarrierName())
                .productDefName(lot.getProductDefName())
                .lotGroupId(lot.getLotGroupId() != null ? String.valueOf(lot.getLotGroupId()) : null)
                .lotGroupName(lot.getLotGroupName())
                .orderId(lot.getOrderId())
                .orderLineNumber(lot.getOrderLineNumber())
                .productionOrderId(lot.getProductionOrderId() != null ? String.valueOf(lot.getProductionOrderId()) : null)
                .seq(lot.getSeq())
                .lotStatus(lot.getLotStatus())
                .productionStatus(lot.getProductionStatus())
                .processStatus(lot.getProcessStatus())
                .quantity(lot.getQuantity())
                .galQuantity(lot.getGalQuantity())
                .mngKey(lot.getMngKey() != null ? String.valueOf(lot.getMngKey()) : null)
                .createTime(lot.getCreateTime())
                .dueDate(lot.getDueDate())
                .validationTime(lot.getValidationTime())
                .jobStartTime(lot.getJobStartTime())
                .jobEndTime(lot.getJobEndTime())
                .mantiRequestState(lot.getMantiRequestState())
                .mantiRequestTime(lot.getMantiRequestTime())
                .mantiReplyTime(lot.getMantiReplyTime())
                .rrnRequestState(lot.getRrnRequestState())
                .rrnRequestTime(lot.getRrnRequestTime())
                .rrnReplyTime(lot.getRrnReplyTime())
                .nextEquipmentName(lot.getNextEquipmentName())
                .holdState(lot.getHoldState())
                .reasonCode(lot.getReasonCode())
                .eventName(lot.getEventName())
                .eventTime(lot.getEventTime())
                .eventUser(lot.getEventUser())
                .eventComment(lot.getEventComment());

        if (carrier != null) {
            builder
                    .carrierId(carrier.getId() != null ? String.valueOf(carrier.getId()) : null)
                    .carrierDefName(carrier.getCarrierDefName())
                    .carrierState(carrier.getCarrierState())
                    .equipmentName(carrier.getEquipmentName())
                    .portName(carrier.getPortName())
                    .zoneName(carrier.getZoneName())
                    .positionTypeName(carrier.getPositionTypeName())
                    .positionName(carrier.getPositionName())
                    .capacity(carrier.getCapacity())
                    .cleanState(carrier.getCleanState())
                    .transportState(carrier.getTransportState())
                    .transportJobId(carrier.getTransportJobId())
                    .carrierHoldState(carrier.getHoldState())
                    .carrierReasonCode(carrier.getReasonCode())
                    .useState(carrier.getUseState())
                    .useCount(carrier.getUseCount())
                    .useCountPerClean(carrier.getUseCountPerClean())
                    .cleanCount(carrier.getCleanCount())
                    .carrierQuantity(carrier.getQuantity())
                    .carrierGalQuantity(carrier.getGalQuantity())
                    .lastCleanTime(carrier.getLastCleanTime())
                    .carrierCreateTime(carrier.getCreateTime())
                    .inboundTime(carrier.getInboundTime())
                    .outboundTime(carrier.getOutboundTime())
                    .containerType(carrier.getContainerType());
        }

        return builder.build();
    }
}
