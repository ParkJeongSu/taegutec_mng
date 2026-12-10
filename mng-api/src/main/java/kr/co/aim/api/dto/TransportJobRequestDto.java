package kr.co.aim.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import kr.co.aim.common.Utils.TsidUtils;
import kr.co.aim.common.handler.HasTransactionInfo;
import kr.co.aim.domain.command.TransportJobCreateCommand;
import kr.co.aim.domain.command.TransportJobStartRequestCommand;
import kr.co.aim.domain.command.TransportJobUpdateCommand;
import lombok.*;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;

import java.time.LocalDateTime;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Schema(description = "반송 작업(TRANSPORT_JOB) 요청 DTO - 출발지(Source)에서 목적지(Destination)까지의 캐리어 반송 요청")
public class TransportJobRequestDto implements HasTransactionInfo {

    @Schema(description = "반송 작업 고유 식별자 (TSID)", example = "877810665130787535")
    private Long id;

    @Schema(description = "반송 작업명", example = "JOB-20261210-0001")
    private String transportJobName;

    @Schema(description = "반송 대상 캐리어명", example = "CARRIER-001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String carrierName;

    @Schema(description = "반송 유형", example = "TRANSFER")
    private String transportType;

    @Schema(description = "반송 작업 상태", example = "QUEUED")
    private String transportJobState;

    @Schema(description = "캐리어 유형", example = "FOUP")
    private String carrierType;

    @Schema(description = "이동 경로 프로파일", example = "NORMAL")
    private String travelProfile;

    @Schema(description = "출발지 설비명", example = "EQP-SRC-01", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sourceEquipmentName;

    @Schema(description = "출발지 존(Zone) 이름", example = "ZONE-A01", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sourceZoneName;

    @Schema(description = "출발지 위치 유형명 (PORT, SHELF 등)", example = "PORT", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sourcePositionTypeName;

    @Schema(description = "출발지 상세 위치명", example = "LOC-SRC-001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sourcePositionName;

    @Schema(description = "목적지 설비명", example = "EQP-DST-01", requiredMode = Schema.RequiredMode.REQUIRED)
    private String destinationEquipmentName;

    @Schema(description = "목적지 존(Zone) 이름", example = "ZONE-B01", requiredMode = Schema.RequiredMode.REQUIRED)
    private String destinationZoneName;

    @Schema(description = "목적지 위치 유형명 (PORT, SHELF 등)", example = "SHELF", requiredMode = Schema.RequiredMode.REQUIRED)
    private String destinationPositionTypeName;

    @Schema(description = "목적지 상세 위치명", example = "LOC-DST-005", requiredMode = Schema.RequiredMode.REQUIRED)
    private String destinationPositionName;

    @Schema(description = "반송 우선순위 (낮을수록 또는 높을수록 우선 - 시스템 정책 기준)", example = "50", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer priority;

    @Schema(description = "에러 코드", example = "ERR-000")
    private String errorCode;

    @Schema(description = "에러 상세 메시지", example = "Normal")
    private String errorText;

    @Schema(description = "반송 요청 출처 (MES, WMS, WCS, UI 등)", example = "MES")
    private String requestSource;

    @Schema(description = "반송 작업 생성 일시", example = "2026-12-10T16:30:00")
    private LocalDateTime createTime;

    @Schema(description = "출발지 반출(Departed) 일시", example = "2026-12-10T16:31:00")
    private LocalDateTime departedTime;

    @Schema(description = "목적지 도착(Arrived) 일시", example = "2026-12-10T16:35:00")
    private LocalDateTime arrivedTime;

    @Schema(description = "사유 코드", example = "NORMAL_TRANSFER")
    private String reasonCode;

    @Schema(description = "이벤트 이름", example = "TransportJobRequested")
    private String eventName;

    @Schema(description = "이벤트 발생 일시", example = "2026-12-10T16:30:00")
    private LocalDateTime eventTime;

    @Schema(description = "이벤트 작업자", example = "SYSTEM")
    private String eventUser;

    @Schema(description = "이벤트 코멘트", example = "Transfer requested from source to destination")
    private String eventComment;

    @Schema(description = "연관 생산/작업 오더 ID", example = "ORD-20261210-01")
    private String orderId;
}