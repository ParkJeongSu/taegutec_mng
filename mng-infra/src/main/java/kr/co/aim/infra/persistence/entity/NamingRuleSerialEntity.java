package kr.co.aim.infra.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
        name = "NAMING_RULE_SERIAL",
        catalog = "NEXBEMNG",
        schema = "dbo",
        uniqueConstraints = @UniqueConstraint(columnNames = {"RULE_ID", "SERIAL_KEY"})
)
public class NamingRuleSerialEntity {

    @Id
    @Column(name = "ID", nullable = false)
    private Long id;

    @Column(name = "RULE_ID", nullable = false)
    private Long ruleId;

    @Column(name = "SERIAL_KEY", nullable = false, length = 100)
    private String serialKey;

    @Column(name = "LAST_SERIAL", nullable = false, length = 40)
    private String lastSerial;

    @Column(name = "PREV_SERIAL", length = 40)
    private String prevSerial;

    @Column(name = "UPDATE_TIME", nullable = false)
    private LocalDateTime updateTime;
}
