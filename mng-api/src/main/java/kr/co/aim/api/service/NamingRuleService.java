package kr.co.aim.api.service;

import kr.co.aim.common.enums.NamingRuleItemType;
import kr.co.aim.common.enums.ResetCycle;
import kr.co.aim.domain.model.NamingRuleDef;
import kr.co.aim.domain.model.NamingRuleItem;
import kr.co.aim.domain.repository.NamingRuleDefRepository;
import kr.co.aim.domain.repository.NamingRuleItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor // final 필드에 대한 생성자를 자동으로 만들어줍니다. (DI)
@Slf4j
public class NamingRuleService {

    private final NamingRuleDefRepository namingRuleDefRepository;
    private final NamingRuleItemRepository namingRuleItemRepository;
    private final NamingRuleSerialService namingRuleSerialService;

    public String getTransportJobName(String systemName, LocalDateTime eventTime) {

        // 1. 원하는 패턴 정의 (G_20260409150200000 형태를 위한 패턴)
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

        // 2. LocalDateTime을 문자열로 변환
        String formattedTime = eventTime.format(formatter);

        // 3. 접두어와 언더바(_) 결합
        return systemName.charAt(0) + "_" + formattedTime;
    }

    @Transactional(value = "mssqlTransactionManager", readOnly = true)
    public String generateName(String ruleName, Map<String, String> params, LocalDateTime eventTime) {
        if (ruleName == null || ruleName.trim().isEmpty()) {
            throw new IllegalArgumentException("ruleName은 필수입니다.");
        }

        LocalDateTime baseTime = (eventTime != null) ? eventTime : LocalDateTime.now();

        Optional<NamingRuleDef> ruleDefOptional = namingRuleDefRepository.findByRuleNameAndUseFlag(ruleName.trim(), "Y");
        if (ruleDefOptional.isEmpty()) {
            throw new IllegalArgumentException("사용 가능한 네이밍 룰이 존재하지 않습니다: " + ruleName);
        }
        NamingRuleDef ruleDef = ruleDefOptional.get();

        List<NamingRuleItem> items = namingRuleItemRepository.findByRuleIdOrderBySeqAsc(ruleDef.getId());
        if (items == null || items.isEmpty()) {
            throw new IllegalStateException("네이밍 룰 구성 항목이 존재하지 않습니다: " + ruleName);
        }

        String delimiter = ruleDef.getDelimiter();
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < items.size(); i++) {
            NamingRuleItem item = items.get(i);
            if (i > 0 && delimiter != null && !delimiter.isEmpty()) {
                result.append(delimiter);
            }

            if (item.getPrefix() != null && !item.getPrefix().isEmpty()) {
                result.append(item.getPrefix());
            }

            String itemType = (item.getItemType() != null) ? item.getItemType().trim().toUpperCase() : "";
            if (NamingRuleItemType.CONSTANT.getValue().equals(itemType)) {
                if (item.getItemValue() != null) {
                    result.append(item.getItemValue());
                }
            } else if (NamingRuleItemType.PARAM.getValue().equals(itemType)) {
                String paramKey = item.getItemValue();
                if (paramKey == null || paramKey.trim().isEmpty()) {
                    throw new IllegalStateException("PARAM 항목의 ITEM_VALUE(파라미터 키명)가 비어 있습니다.");
                }
                String paramValue = (params != null) ? params.get(paramKey) : null;
                if (paramValue == null || paramValue.trim().isEmpty()) {
                    throw new IllegalArgumentException("필수 파라미터가 누락되었습니다: " + paramKey);
                }
                result.append(paramValue);
            } else if (NamingRuleItemType.DATE.getValue().equals(itemType)) {
                String pattern = item.getItemValue();
                if (pattern == null || pattern.trim().isEmpty()) {
                    throw new IllegalStateException("DATE 항목의 ITEM_VALUE(날짜 포맷 패턴)가 비어 있습니다.");
                }
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
                result.append(baseTime.format(formatter));
            } else if (NamingRuleItemType.SERIAL.getValue().equals(itemType)) {
                String serialKey = resolveSerialKey(item.getResetCycle(), baseTime, result.toString());
                String serial = namingRuleSerialService.nextSerial(ruleDef.getId(), serialKey, item);
                result.append(serial);
            } else {
                throw new IllegalArgumentException("지원하지 않는 ITEM_TYPE입니다: " + item.getItemType());
            }

            if (item.getSuffix() != null && !item.getSuffix().isEmpty()) {
                result.append(item.getSuffix());
            }
        }

        if (ruleDef.getTotalMaxLen() != null && result.length() > ruleDef.getTotalMaxLen()) {
            throw new IllegalStateException("생성된 이름 길이가 최대 허용 길이를 초과했습니다. length="
                    + result.length() + ", max=" + ruleDef.getTotalMaxLen());
        }

        return result.toString();
    }

    private String resolveSerialKey(String resetCycle, LocalDateTime baseTime, String currentPrefix) {
        if (resetCycle == null || resetCycle.trim().isEmpty()) {
            return currentPrefix;
        }
        String cycle = resetCycle.trim().toUpperCase();
        if (ResetCycle.DAILY.getValue().equals(cycle)) {
            return baseTime.format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        } else if (ResetCycle.MONTHLY.getValue().equals(cycle)) {
            return baseTime.format(DateTimeFormatter.ofPattern("yyyyMM"));
        } else if (ResetCycle.NONE.getValue().equals(cycle)) {
            return "GLOBAL";
        } else if (ResetCycle.BY_PREFIX.getValue().equals(cycle)) {
            return currentPrefix;
        }
        return currentPrefix;
    }
}
