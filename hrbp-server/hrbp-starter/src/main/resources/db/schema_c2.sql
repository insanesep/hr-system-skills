-- C 组：考勤规则/异常、岗位映射
USE hrbp;

-- 班次
CREATE TABLE IF NOT EXISTS att_shift (
    id BIGINT PRIMARY KEY,
    shift_name VARCHAR(32) NOT NULL UNIQUE,
    work_start TIME NOT NULL,
    work_end TIME NOT NULL,
    check_times INT DEFAULT 2 COMMENT '打卡次数',
    flexible_minutes INT DEFAULT 0 COMMENT '弹性分钟',
    cross_day TINYINT DEFAULT 0 COMMENT '跨天标记',
    status TINYINT DEFAULT 1,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
);

-- 考勤组
CREATE TABLE IF NOT EXISTS att_group (
    id BIGINT PRIMARY KEY,
    group_name VARCHAR(64) NOT NULL UNIQUE,
    org_scope VARCHAR(128) COMMENT '组织范围',
    shift_id BIGINT NOT NULL,
    late_tolerance INT DEFAULT 10 COMMENT '迟到容差(分钟)',
    confirm_deadline INT DEFAULT 5 COMMENT '月度确认截止日(每月几日)',
    status TINYINT DEFAULT 1,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
);

-- 节假日
CREATE TABLE IF NOT EXISTS att_holiday (
    id BIGINT PRIMARY KEY,
    holiday_date DATE NOT NULL UNIQUE,
    holiday_name VARCHAR(32) NOT NULL,
    holiday_type VARCHAR(8) DEFAULT '节假日' COMMENT '节假日/调休工作日',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
);

-- 考勤异常（待处理/已处理/已忽略）
CREATE TABLE IF NOT EXISTS att_exception (
    id BIGINT PRIMARY KEY,
    emp_id BIGINT NOT NULL,
    emp_name VARCHAR(64),
    att_date DATE NOT NULL,
    exception_type VARCHAR(16) NOT NULL COMMENT '迟到/早退/缺卡/旷工',
    status VARCHAR(8) DEFAULT '待处理' COMMENT '待处理/已处理/已忽略',
    handle_note VARCHAR(256),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_emp_date_type (emp_id, att_date, exception_type)
);

-- 岗位映射（员工当前职位 → 标准职位）
CREATE TABLE IF NOT EXISTS pos_mapping (
    id BIGINT PRIMARY KEY,
    emp_id BIGINT NOT NULL UNIQUE,
    emp_no VARCHAR(32),
    emp_name VARCHAR(64),
    current_position VARCHAR(64) COMMENT '员工当前职位名称',
    job_level VARCHAR(8),
    std_position_id BIGINT,
    std_position_name VARCHAR(64),
    match_result VARCHAR(16) NOT NULL COMMENT '一致/命名不一致/职级错配/层级未建设/序列未建设/无法匹配',
    switch_status VARCHAR(8) DEFAULT '待处理' COMMENT '待处理/待切换/已切换/无需切换/已忽略',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    KEY idx_match (match_result),
    KEY idx_switch (switch_status)
);
