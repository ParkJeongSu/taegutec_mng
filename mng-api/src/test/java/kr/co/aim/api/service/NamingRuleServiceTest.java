package kr.co.aim.api.service;

import kr.co.aim.common.Utils.TsidUtils;
import kr.co.aim.common.enums.NamingRuleItemType;
import kr.co.aim.common.enums.NamingRuleSerialType;
import kr.co.aim.common.enums.ResetCycle;
import kr.co.aim.domain.model.NamingRuleDef;
import kr.co.aim.domain.model.NamingRuleItem;
import kr.co.aim.domain.repository.NamingRuleDefRepository;
import kr.co.aim.domain.repository.NamingRuleItemRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "factory.type=powder")
@Transactional("mssqlTransactionManager")
class NamingRuleServiceTest {

    @Autowired
    private NamingRuleService namingRuleService;

    @Autowired
    private NamingRuleDefRepository namingRuleDefRepository;

    @Autowired
    private NamingRuleItemRepository namingRuleItemRepository;

    @Test
    @DisplayName("1. getTransportJobName 포맷 생성 검증")
    void testGetTransportJobName() {
        // Given
        String systemName = "Gantry";
        LocalDateTime eventTime = LocalDateTime.of(2026, 4, 9, 15, 2, 0, 0);

        // When
        String result = namingRuleService.getTransportJobName(systemName, eventTime);

        // Then
        System.out.println("=== [Test 1] getTransportJobName 결과 ===");
        System.out.println("입력 systemName: " + systemName + " | eventTime: " + eventTime);
        System.out.println("생성 결과: " + result);

        assertEquals("G_20260409150200000", result);
    }

    @Test
    @DisplayName("2. PARAM + BY_PREFIX 시리얼(lotName-xx) 채번 및 접두어 분리 검증")
    void testByPrefixSerial() {
        // Given
        String ruleName = "TEST_RULE_" + TsidUtils.nextId();
        NamingRuleDef def = saveRuleDef(ruleName, null, 40, "Y");
        saveRuleItem(def.getId(), 1, NamingRuleItemType.PARAM.getValue(), "lotName", null, null, null, null, null);
        saveRuleItem(def.getId(), 2, NamingRuleItemType.SERIAL.getValue(), NamingRuleSerialType.NUMERIC.getValue(),
                2, "-", null, null, ResetCycle.BY_PREFIX.getValue());

        Map<String, String> params1 = new HashMap<>();
        params1.put("lotName", "LOT001");

        Map<String, String> params2 = new HashMap<>();
        params2.put("lotName", "LOT002");

        LocalDateTime now = LocalDateTime.of(2026, 12, 30, 10, 0, 0);

        // When
        String name1 = namingRuleService.generateName(ruleName, params1, now);
        String name2 = namingRuleService.generateName(ruleName, params1, now);
        String name3 = namingRuleService.generateName(ruleName, params2, now);

        // Then
        System.out.println("=== [Test 2] PARAM + BY_PREFIX 시리얼 채번 결과 ===");
        System.out.println("ruleName: " + ruleName);
        System.out.println("LOT001 #1: " + name1);
        System.out.println("LOT001 #2: " + name2);
        System.out.println("LOT002 #1: " + name3);

        assertEquals("LOT001-01", name1);
        assertEquals("LOT001-02", name2);
        assertEquals("LOT002-01", name3);
    }

    @Test
    @DisplayName("3. CONSTANT + DATE + DAILY 시리얼 일자별 초기화 검증")
    void testDailyResetCycle() {
        // Given
        String ruleName = "TEST_RULE_" + TsidUtils.nextId();
        NamingRuleDef def = saveRuleDef(ruleName, null, 40, "Y");
        saveRuleItem(def.getId(), 1, NamingRuleItemType.CONSTANT.getValue(), "PK", null, null, null, null, null);
        saveRuleItem(def.getId(), 2, NamingRuleItemType.DATE.getValue(), "yyyyMMdd", null, null, null, null, null);
        saveRuleItem(def.getId(), 3, NamingRuleItemType.SERIAL.getValue(), NamingRuleSerialType.NUMERIC.getValue(),
                3, null, null, null, ResetCycle.DAILY.getValue());

        LocalDateTime day1 = LocalDateTime.of(2026, 12, 30, 23, 59, 0);
        LocalDateTime day2 = LocalDateTime.of(2026, 12, 31, 0, 1, 0);

        // When
        String d1First = namingRuleService.generateName(ruleName, null, day1);
        String d1Second = namingRuleService.generateName(ruleName, null, day1);
        String d2First = namingRuleService.generateName(ruleName, null, day2);

        // Then
        System.out.println("=== [Test 3] CONSTANT + DATE + DAILY 시리얼 결과 ===");
        System.out.println("ruleName: " + ruleName);
        System.out.println("2026-12-30 #1: " + d1First);
        System.out.println("2026-12-30 #2: " + d1Second);
        System.out.println("2026-12-31 #1: " + d2First);

        assertEquals("PK20261230001", d1First);
        assertEquals("PK20261230002", d1Second);
        assertEquals("PK20261231001", d2First);
    }

    @Test
    @DisplayName("4. MONTHLY 및 NONE(GLOBAL) 시리얼 검증")
    void testMonthlyAndNoneResetCycle() {
        // Given - MONTHLY
        String monthlyRuleName = "TEST_MONTHLY_" + TsidUtils.nextId();
        NamingRuleDef monthlyDef = saveRuleDef(monthlyRuleName, null, 40, "Y");
        saveRuleItem(monthlyDef.getId(), 1, NamingRuleItemType.CONSTANT.getValue(), "M", null, null, null, null, null);
        saveRuleItem(monthlyDef.getId(), 2, NamingRuleItemType.DATE.getValue(), "yyyyMM", null, null, null, null, null);
        saveRuleItem(monthlyDef.getId(), 3, NamingRuleItemType.SERIAL.getValue(), NamingRuleSerialType.NUMERIC.getValue(),
                3, null, null, null, ResetCycle.MONTHLY.getValue());

        LocalDateTime nov15 = LocalDateTime.of(2026, 11, 15, 9, 0, 0);
        LocalDateTime nov20 = LocalDateTime.of(2026, 11, 20, 9, 0, 0);
        LocalDateTime dec01 = LocalDateTime.of(2026, 12, 1, 9, 0, 0);

        String m1 = namingRuleService.generateName(monthlyRuleName, null, nov15);
        String m2 = namingRuleService.generateName(monthlyRuleName, null, nov20);
        String m3 = namingRuleService.generateName(monthlyRuleName, null, dec01);

        // Given - NONE (GLOBAL)
        String noneRuleName = "TEST_NONE_" + TsidUtils.nextId();
        NamingRuleDef noneDef = saveRuleDef(noneRuleName, null, 40, "Y");
        saveRuleItem(noneDef.getId(), 1, NamingRuleItemType.PARAM.getValue(), "prefix", null, null, null, null, null);
        saveRuleItem(noneDef.getId(), 2, NamingRuleItemType.SERIAL.getValue(), NamingRuleSerialType.NUMERIC.getValue(),
                3, "-", null, null, ResetCycle.NONE.getValue());

        Map<String, String> pA = new HashMap<>();
        pA.put("prefix", "A");
        Map<String, String> pB = new HashMap<>();
        pB.put("prefix", "B");

        String n1 = namingRuleService.generateName(noneRuleName, pA, nov15);
        String n2 = namingRuleService.generateName(noneRuleName, pB, dec01);

        // Then
        System.out.println("=== [Test 4] MONTHLY 및 NONE(GLOBAL) 시리얼 결과 ===");
        System.out.println("MONTHLY (2026-11-15): " + m1);
        System.out.println("MONTHLY (2026-11-20): " + m2);
        System.out.println("MONTHLY (2026-12-01): " + m3);
        System.out.println("NONE (prefix=A, 2026-11-15): " + n1);
        System.out.println("NONE (prefix=B, 2026-12-01): " + n2);

        assertEquals("M202611001", m1);
        assertEquals("M202611002", m2);
        assertEquals("M202612001", m3);
        assertEquals("A-001", n1);
        assertEquals("B-002", n2);
    }

    @Test
    @DisplayName("5. ALPHANUMERIC 및 제외 문자(EXCLUDE_CHARS) 건너뛰기 검증")
    void testAlphaNumericAndExcludeChars() {
        // Given - NUMERIC with EXCLUDE_CHARS="2,4"
        String numRuleName = "TEST_NUM_EX_" + TsidUtils.nextId();
        NamingRuleDef numDef = saveRuleDef(numRuleName, null, 20, "Y");
        saveRuleItem(numDef.getId(), 1, NamingRuleItemType.SERIAL.getValue(), NamingRuleSerialType.NUMERIC.getValue(),
                2, null, null, "2,4", ResetCycle.NONE.getValue());

        String num1 = namingRuleService.generateName(numRuleName, null, LocalDateTime.now());
        String num2 = namingRuleService.generateName(numRuleName, null, LocalDateTime.now());
        String num3 = namingRuleService.generateName(numRuleName, null, LocalDateTime.now());

        // Given - ALPHANUMERIC with EXCLUDE_CHARS="I,O"
        String alphaRuleName = "TEST_ALPHA_EX_" + TsidUtils.nextId();
        NamingRuleDef alphaDef = saveRuleDef(alphaRuleName, null, 20, "Y");
        saveRuleItem(alphaDef.getId(), 1, NamingRuleItemType.SERIAL.getValue(), NamingRuleSerialType.ALPHANUMERIC.getValue(),
                2, null, null, "I,O", ResetCycle.NONE.getValue());

        System.out.println("=== [Test 5] ALPHANUMERIC 및 EXCLUDE_CHARS 검증 ===");
        System.out.println("NUMERIC (exclude 2,4): " + num1 + ", " + num2 + ", " + num3);

        assertEquals("01", num1);
        assertEquals("03", num2);
        assertEquals("05", num3);

        // 01..09 (9회) -> 0A..0Z 중 I,O 건너뛰는지 포함하여 총 34회 확인
        String lastAlpha = null;
        for (int i = 0; i < 26; i++) {
            String generated = namingRuleService.generateName(alphaRuleName, null, LocalDateTime.now());
            System.out.println("ALPHANUMERIC #" + (i + 1) + ": " + generated);
            assertFalse(generated.contains("I"), "제외 문자 I가 포함되면 안 됩니다: " + generated);
            assertFalse(generated.contains("O"), "제외 문자 O가 포함되면 안 됩니다: " + generated);
            lastAlpha = generated;
        }
        assertNotNull(lastAlpha);
    }

    @Test
    @DisplayName("6. 필수 파라미터 누락 및 TOTAL_MAX_LEN 초과 예외 검증")
    void testMissingParamAndMaxLenException() {
        // Given
        String ruleName = "TEST_ERR_" + TsidUtils.nextId();
        NamingRuleDef def = saveRuleDef(ruleName, null, 5, "Y");
        saveRuleItem(def.getId(), 1, NamingRuleItemType.PARAM.getValue(), "lotName", null, null, null, null, null);

        System.out.println("=== [Test 6] 필수 파라미터 누락 및 TOTAL_MAX_LEN 초과 예외 검증 ===");

        // Case 1: 필수 파라미터 누락 -> IllegalArgumentException
        Map<String, String> emptyParams = new HashMap<>();
        try {
            namingRuleService.generateName(ruleName, emptyParams, LocalDateTime.now());
            fail("필수 파라미터 누락 시 IllegalArgumentException이 발생해야 합니다.");
        } catch (IllegalArgumentException e) {
            System.out.println("필수 파라미터 누락 예외 확인: " + e.getMessage());
        }

        // Case 2: TOTAL_MAX_LEN 초과 -> IllegalStateException
        Map<String, String> longParams = new HashMap<>();
        longParams.put("lotName", "LOT123456"); // 길이 9 > max 5
        try {
            namingRuleService.generateName(ruleName, longParams, LocalDateTime.now());
            fail("TOTAL_MAX_LEN 초과 시 IllegalStateException이 발생해야 합니다.");
        } catch (IllegalStateException e) {
            System.out.println("TOTAL_MAX_LEN 초과 예외 확인: " + e.getMessage());
        }
    }

    @Test
    @DisplayName("7. 존재하지 않는 ruleName 조회 시 예외 검증")
    void testNotFoundRuleException() {
        System.out.println("=== [Test 7] 존재하지 않는 ruleName / USE_FLAG='N' 예외 검증 ===");

        // Case 1: 존재하지 않는 ruleName
        String unknownRule = "UNKNOWN_RULE_" + TsidUtils.nextId();
        try {
            namingRuleService.generateName(unknownRule, null, LocalDateTime.now());
            fail("존재하지 않는 ruleName 조회 시 IllegalArgumentException이 발생해야 합니다.");
        } catch (IllegalArgumentException e) {
            System.out.println("미존재 ruleName 예외 확인: " + e.getMessage());
        }

        // Case 2: USE_FLAG = 'N'
        String disabledRule = "DISABLED_RULE_" + TsidUtils.nextId();
        NamingRuleDef disabledDef = saveRuleDef(disabledRule, null, 40, "N");
        saveRuleItem(disabledDef.getId(), 1, NamingRuleItemType.CONSTANT.getValue(), "TEST", null, null, null, null, null);
        try {
            namingRuleService.generateName(disabledRule, null, LocalDateTime.now());
            fail("USE_FLAG='N' 룰 호출 시 IllegalArgumentException이 발생해야 합니다.");
        } catch (IllegalArgumentException e) {
            System.out.println("USE_FLAG='N' 예외 확인: " + e.getMessage());
        }
    }

    private NamingRuleDef saveRuleDef(String ruleName, String delimiter, Integer totalMaxLen, String useFlag) {
        NamingRuleDef def = NamingRuleDef.builder()
                .id(TsidUtils.nextId())
                .ruleName(ruleName)
                .delimiter(delimiter)
                .totalMaxLen(totalMaxLen)
                .useFlag(useFlag)
                .description("Test rule: " + ruleName)
                .eventName("Created")
                .eventTime(LocalDateTime.now())
                .eventUser("TEST")
                .eventComment("JUnit test setup")
                .build();
        return namingRuleDefRepository.save(def);
    }

    private NamingRuleItem saveRuleItem(Long ruleId, int seq, String itemType, String itemValue,
                                        Integer itemLength, String prefix, String suffix,
                                        String excludeChars, String resetCycle) {
        NamingRuleItem item = NamingRuleItem.builder()
                .id(TsidUtils.nextId())
                .ruleId(ruleId)
                .seq(seq)
                .itemType(itemType)
                .itemValue(itemValue)
                .itemLength(itemLength)
                .prefix(prefix)
                .suffix(suffix)
                .excludeChars(excludeChars)
                .resetCycle(resetCycle)
                .build();
        return namingRuleItemRepository.save(item);
    }
}
