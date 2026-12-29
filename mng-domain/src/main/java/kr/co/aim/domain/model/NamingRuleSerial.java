package kr.co.aim.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class NamingRuleSerial {

    private Long id;
    private Long ruleId;
    private String serialKey;
    private String lastSerial;
    private String prevSerial;
    private LocalDateTime updateTime;
}
