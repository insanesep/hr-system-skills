-- D 组：绩效名单/目标对齐、看板配置
USE hrbp;

CREATE TABLE IF NOT EXISTS perf_roster (
    id BIGINT PRIMARY KEY,
    period_id BIGINT NOT NULL,
    emp_id BIGINT NOT NULL,
    emp_name VARCHAR(64),
    dept_name VARCHAR(64),
    included TINYINT DEFAULT 1 COMMENT '纳入考核',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_period_emp (period_id, emp_id)
);

ALTER TABLE perf_target ADD COLUMN aligned_to BIGINT COMMENT '对齐目标id（仅展示不参与计算）';

CREATE TABLE IF NOT EXISTS recruit_channel_config (
    id BIGINT PRIMARY KEY,
    channel_name VARCHAR(32) NOT NULL UNIQUE,
    cost_per_cv DECIMAL(10,2) DEFAULT 0 COMMENT '单简历费用',
    status TINYINT DEFAULT 1,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
);

CREATE TABLE IF NOT EXISTS recruit_salary_band (
    id BIGINT PRIMARY KEY,
    job_level VARCHAR(8) NOT NULL UNIQUE,
    band_min DECIMAL(14,2),
    band_max DECIMAL(14,2),
    rise_warn_pct DECIMAL(5,2) DEFAULT 15 COMMENT '涨幅预警线%',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
);

CREATE TABLE IF NOT EXISTS recruit_eff_config (
    id BIGINT PRIMARY KEY,
    quarter VARCHAR(8) NOT NULL,
    hr_name VARCHAR(64) NOT NULL,
    fte DECIMAL(4,1) DEFAULT 1 COMMENT '投入人力',
    funnel_weight DECIMAL(5,2) DEFAULT 1 COMMENT '漏斗贡献分权重',
    diagnosis_low DECIMAL(5,1) DEFAULT 60 COMMENT '诊断阈值(分)',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_quarter_hr (quarter, hr_name)
);

INSERT INTO recruit_channel_config (id, channel_name, cost_per_cv) VALUES
(9701,'BOSS直聘',50),(9702,'猎聘',80),(9703,'内推',0),(9704,'官网',0),(9705,'猎头',300)
ON DUPLICATE KEY UPDATE cost_per_cv = VALUES(cost_per_cv);

INSERT INTO recruit_salary_band (id, job_level, band_min, band_max, rise_warn_pct) VALUES
(9711,'P3',120000,200000,15),(9712,'P4',180000,280000,15),(9713,'P5',250000,380000,15),
(9714,'P6',320000,480000,15),(9715,'P7',420000,600000,15),(9716,'M3',300000,520000,15),(9717,'M4',450000,700000,15)
ON DUPLICATE KEY UPDATE band_max = VALUES(band_max);

INSERT INTO recruit_eff_config (id, quarter, hr_name, fte, funnel_weight, diagnosis_low) VALUES
(9721,'2026Q4','刘洋',1,1,60)
ON DUPLICATE KEY UPDATE fte = VALUES(fte);
