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

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
        name = "NAMING_RULE_ITEM",
        catalog = "NEXBEMNG",
        schema = "dbo",
        uniqueConstraints = @UniqueConstraint(columnNames = {"RULE_ID", "SEQ"})
)
public class NamingRuleItemEntity {

    @Id
    @Column(name = "ID", nullable = false)
    private Long id;

    @Column(name = "RULE_ID", nullable = false)
    private Long ruleId;

    @Column(name = "SEQ", nullable = false)
    private Integer seq;

    @Column(name = "ITEM_TYPE", nullable = false, length = 20)
    private String itemType;

    @Column(name = "ITEM_VALUE", length = 100)
    private String itemValue;

    @Column(name = "ITEM_LENGTH")
    private Integer itemLength;

    @Column(name = "PREFIX", length = 10)
    private String prefix;

    @Column(name = "SUFFIX", length = 10)
    private String suffix;

    @Column(name = "EXCLUDE_CHARS", length = 40)
    private String excludeChars;

    @Column(name = "RESET_CYCLE", length = 20)
    private String resetCycle;
}
