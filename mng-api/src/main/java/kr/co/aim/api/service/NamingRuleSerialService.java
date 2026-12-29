package kr.co.aim.api.service;

import kr.co.aim.common.Utils.TsidUtils;
import kr.co.aim.common.enums.NamingRuleSerialType;
import kr.co.aim.domain.model.NamingRuleItem;
import kr.co.aim.domain.model.NamingRuleSerial;
import kr.co.aim.domain.repository.NamingRuleSerialRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class NamingRuleSerialService {

    private static final int MAX_RETRY_COUNT = 3;

    private final NamingRuleSerialRepository namingRuleSerialRepository;

    @Transactional(value = "mssqlTransactionManager", propagation = Propagation.REQUIRES_NEW)
    public String nextSerial(Long ruleId, String serialKey, NamingRuleItem item) {
        if (ruleId == null) {
            throw new IllegalArgumentException("ruleId는 필수입니다.");
        }
        if (serialKey == null || serialKey.trim().isEmpty()) {
            throw new IllegalArgumentException("serialKey는 필수입니다.");
        }
        if (item == null) {
            throw new IllegalArgumentException("NamingRuleItem 정보는 필수입니다.");
        }

        int length = (item.getItemLength() != null && item.getItemLength() > 0) ? item.getItemLength() : 4;
        String serialType = (item.getItemValue() != null && !item.getItemValue().trim().isEmpty())
                ? item.getItemValue().trim().toUpperCase()
                : NamingRuleSerialType.NUMERIC.getValue();
        List<Character> alphabet = buildAlphabet(serialType, item.getExcludeChars());

        for (int attempt = 1; attempt <= MAX_RETRY_COUNT; attempt++) {
            try {
                Optional<NamingRuleSerial> optional = namingRuleSerialRepository.findLockByRuleIdAndSerialKey(ruleId, serialKey);
                LocalDateTime now = LocalDateTime.now();

                if (optional.isEmpty()) {
                    String initialSerial = buildInitialSerial(length, alphabet);
                    NamingRuleSerial created = NamingRuleSerial.builder()
                            .id(TsidUtils.nextId())
                            .ruleId(ruleId)
                            .serialKey(serialKey)
                            .lastSerial(initialSerial)
                            .prevSerial(null)
                            .updateTime(now)
                            .build();
                    namingRuleSerialRepository.save(created);
                    return initialSerial;
                } else {
                    NamingRuleSerial existing = optional.get();
                    String prev = existing.getLastSerial();
                    String next = incrementSerial(prev, length, alphabet, ruleId, serialKey);
                    existing.setPrevSerial(prev);
                    existing.setLastSerial(next);
                    existing.setUpdateTime(now);
                    namingRuleSerialRepository.save(existing);
                    return next;
                }
            } catch (DataIntegrityViolationException e) {
                log.warn("Concurrent insert detected for NamingRuleSerial [ruleId={}, serialKey={}, attempt={}/{}]",
                        ruleId, serialKey, attempt, MAX_RETRY_COUNT);
                if (attempt == MAX_RETRY_COUNT) {
                    throw new IllegalStateException("시리얼 채번 중 동시성 충돌 재시도 한도를 초과했습니다. ruleId=" + ruleId + ", serialKey=" + serialKey, e);
                }
            }
        }

        throw new IllegalStateException("시리얼 채번에 실패했습니다. ruleId=" + ruleId + ", serialKey=" + serialKey);
    }

    private List<Character> buildAlphabet(String serialType, String excludeChars) {
        Set<Character> excluded = new HashSet<>();
        if (excludeChars != null && !excludeChars.trim().isEmpty()) {
            String[] tokens = excludeChars.split(",");
            for (String token : tokens) {
                String trimmed = token.trim().toUpperCase();
                if (!trimmed.isEmpty()) {
                    excluded.add(trimmed.charAt(0));
                }
            }
        }

        List<Character> alphabet = new ArrayList<>();
        if (NamingRuleSerialType.NUMERIC.getValue().equals(serialType)) {
            for (char c = '0'; c <= '9'; c++) {
                if (!excluded.contains(c)) {
                    alphabet.add(c);
                }
            }
        } else if (NamingRuleSerialType.ALPHANUMERIC.getValue().equals(serialType)) {
            for (char c = '0'; c <= '9'; c++) {
                if (!excluded.contains(c)) {
                    alphabet.add(c);
                }
            }
            for (char c = 'A'; c <= 'Z'; c++) {
                if (!excluded.contains(c)) {
                    alphabet.add(c);
                }
            }
        } else {
            throw new IllegalArgumentException("지원하지 않는 SERIAL 타입입니다: " + serialType);
        }

        if (alphabet.size() < 2) {
            throw new IllegalStateException("사용 가능한 시리얼 문자 집합이 부족합니다.");
        }
        return alphabet;
    }

    private String buildInitialSerial(int length, List<Character> alphabet) {
        char zeroChar = alphabet.get(0);
        char oneChar = alphabet.get(1);
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length - 1; i++) {
            sb.append(zeroChar);
        }
        sb.append(oneChar);
        return sb.toString();
    }

    private String incrementSerial(String current, int length, List<Character> alphabet, Long ruleId, String serialKey) {
        if (current == null || current.trim().isEmpty()) {
            return buildInitialSerial(length, alphabet);
        }

        String normalized = current.trim().toUpperCase();
        if (normalized.length() < length) {
            StringBuilder padded = new StringBuilder(length);
            char zeroChar = alphabet.get(0);
            for (int i = normalized.length(); i < length; i++) {
                padded.append(zeroChar);
            }
            padded.append(normalized);
            normalized = padded.toString();
        } else if (normalized.length() > length) {
            throw new IllegalStateException("저장된 시리얼 길이가 설정 길이를 초과했습니다. serial=" + normalized + ", length=" + length);
        }

        char[] chars = normalized.toCharArray();
        char zeroChar = alphabet.get(0);
        boolean carry = true;

        for (int i = chars.length - 1; i >= 0; i--) {
            int idx = alphabet.indexOf(chars[i]);
            if (idx < 0) {
                throw new IllegalStateException("유효하지 않은 시리얼 문자가 포함되어 있습니다: " + chars[i]);
            }
            if (idx < alphabet.size() - 1) {
                chars[i] = alphabet.get(idx + 1);
                carry = false;
                break;
            } else {
                chars[i] = zeroChar;
            }
        }

        if (carry) {
            throw new IllegalStateException("시리얼 번호가 최대치에 도달했습니다. ruleId=" + ruleId + ", serialKey=" + serialKey);
        }

        return new String(chars);
    }
}
