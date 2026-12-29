-- =============================================================================
-- NamingRule Engine DDL (MSSQL / NEXBEMNG.dbo)
-- =============================================================================

-- 1. NAMING_RULE_DEF (네이밍 룰 마스터)
CREATE TABLE dbo.NAMING_RULE_DEF (
    ID              bigint          NOT NULL,
    RULE_NAME       varchar(60)     NOT NULL,
    DELIMITER       varchar(10)     NULL,
    TOTAL_MAX_LEN   int             NULL,
    USE_FLAG        varchar(1)      NOT NULL CONSTRAINT DF_NAMING_RULE_DEF_USE_FLAG DEFAULT 'Y',
    DESCRIPTION     varchar(200)    NULL,
    EVENT_NAME      varchar(40)     NULL,
    EVENT_TIME      datetime2       NULL,
    EVENT_USER      varchar(40)     NULL,
    EVENT_COMMENT   varchar(100)    NULL,
    CONSTRAINT PK_NAMING_RULE_DEF PRIMARY KEY CLUSTERED (ID),
    CONSTRAINT UQ_NAMING_RULE_DEF_RULE_NAME UNIQUE (RULE_NAME)
);

-- 2. NAMING_RULE_ITEM (네이밍 룰 구성 섹션)
CREATE TABLE dbo.NAMING_RULE_ITEM (
    ID              bigint          NOT NULL,
    RULE_ID         bigint          NOT NULL,
    SEQ             int             NOT NULL,
    ITEM_TYPE       varchar(20)     NOT NULL, -- CONSTANT | PARAM | DATE | SERIAL
    ITEM_VALUE      varchar(100)    NULL,     -- CONSTANT: 고정값 / PARAM: 키명 / DATE: 포맷 / SERIAL: NUMERIC|ALPHANUMERIC
    ITEM_LENGTH     int             NULL,     -- SERIAL 자릿수
    PREFIX          varchar(10)     NULL,
    SUFFIX          varchar(10)     NULL,
    EXCLUDE_CHARS   varchar(40)     NULL,     -- 시리얼 제외 문자 (예: I,O)
    RESET_CYCLE     varchar(20)     NULL,     -- NONE | BY_PREFIX | DAILY | MONTHLY
    CONSTRAINT PK_NAMING_RULE_ITEM PRIMARY KEY CLUSTERED (ID),
    CONSTRAINT UQ_NAMING_RULE_ITEM_RULE_SEQ UNIQUE (RULE_ID, SEQ)
);

-- 3. NAMING_RULE_SERIAL (시리얼 현재값)
CREATE TABLE dbo.NAMING_RULE_SERIAL (
    ID              bigint          NOT NULL,
    RULE_ID         bigint          NOT NULL,
    SERIAL_KEY      varchar(100)    NOT NULL,
    LAST_SERIAL     varchar(40)     NOT NULL,
    PREV_SERIAL     varchar(40)     NULL,
    UPDATE_TIME     datetime2       NOT NULL,
    CONSTRAINT PK_NAMING_RULE_SERIAL PRIMARY KEY CLUSTERED (ID),
    CONSTRAINT UQ_NAMING_RULE_SERIAL_RULE_KEY UNIQUE (RULE_ID, SERIAL_KEY)
);

-- =============================================================================
-- 샘플 데이터: LOT_PACKING_NO (LOT001-01, LOT001-02 ... 형태)
-- =============================================================================
INSERT INTO dbo.NAMING_RULE_DEF (
    ID, RULE_NAME, DELIMITER, TOTAL_MAX_LEN, USE_FLAG, DESCRIPTION,
    EVENT_NAME, EVENT_TIME, EVENT_USER, EVENT_COMMENT
) VALUES (
    900000000000000001, 'LOT_PACKING_NO', NULL, 40, 'Y', 'Lot 패킹 번호 채번 룰 (lotName-xx)',
    'Created', SYSDATETIME(), 'SYSTEM', 'Initial sample naming rule'
);

INSERT INTO dbo.NAMING_RULE_ITEM (
    ID, RULE_ID, SEQ, ITEM_TYPE, ITEM_VALUE, ITEM_LENGTH, PREFIX, SUFFIX, EXCLUDE_CHARS, RESET_CYCLE
) VALUES (
    900000000000000002, 900000000000000001, 1, 'PARAM', 'lotName', NULL, NULL, NULL, NULL, NULL
);

INSERT INTO dbo.NAMING_RULE_ITEM (
    ID, RULE_ID, SEQ, ITEM_TYPE, ITEM_VALUE, ITEM_LENGTH, PREFIX, SUFFIX, EXCLUDE_CHARS, RESET_CYCLE
) VALUES (
    900000000000000003, 900000000000000001, 2, 'SERIAL', 'NUMERIC', 2, '-', NULL, NULL, 'BY_PREFIX'
);
