package kr.co.aim.infra.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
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
@Table(name = "NAMING_RULE_DEF", catalog = "NEXBEMNG", schema = "dbo")
public class NamingRuleDefEntity {

    @Id
    @Column(name = "ID", nullable = false)
    private Long id;

    @Column(name = "RULE_NAME", nullable = false, unique = true, length = 60)
    private String ruleName;

    @Column(name = "DELIMITER", length = 10)
    private String delimiter;

    @Column(name = "TOTAL_MAX_LEN")
    private Integer totalMaxLen;

    @Column(name = "USE_FLAG", nullable = false, length = 1)
    private String useFlag;

    @Column(name = "DESCRIPTION", length = 200)
    private String description;

    @Column(name = "EVENT_NAME", length = 40)
    private String eventName;

    @Column(name = "EVENT_TIME")
    private LocalDateTime eventTime;

    @Column(name = "EVENT_USER", length = 40)
    private String eventUser;

    @Column(name = "EVENT_COMMENT", length = 100)
    private String eventComment;
}
