package kr.co.aim.infra.persistence.db2entity.powder;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "IDOCP")
@Builder
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IdocPEntity {

    @Id
    @Column(name = "LINEID")
    private Long lineId;

    @Column(name = "IDOCTYPID")
    private Long idocTypId;

    @Column(name = "STATE")
    private Long state;

    @Column(name = "ERRORCODE")
    private Long errorCode;

    @Column(name = "SOURCE")
    private Long source;

    @Column(name = "DESTINATION")
    private Long destination;

    @CreationTimestamp
    @Column(name = "DTIMECRE", updatable = false)
    private LocalDateTime dtimeCre;

    @UpdateTimestamp
    @Column(name = "DTIMEMOD")
    private LocalDateTime dtimeMod;

    @Column(name = "USRMOD")
    private String usrMod;

    @Column(name = "PGMMOD")
    private String pgmMod;

    @Column(name = "MODCNT")
    private Long modCnt;
}
