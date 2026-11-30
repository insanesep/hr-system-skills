-- B 组：流程深度
USE hrbp;

-- B1 离职交接事项（类型6类，默认工作交接/资产归还/账号停用为必备）
CREATE TABLE IF NOT EXISTS off_handover_item (
    id BIGINT PRIMARY KEY,
    off_id BIGINT NOT NULL,
    item_type VARCHAR(16) NOT NULL COMMENT '工作交接/资产归还/账号停用/财务结算/合同文件/其他',
    item_name VARCHAR(128) NOT NULL,
    is_required TINYINT DEFAULT 0 COMMENT '必备项',
    status VARCHAR(8) DEFAULT '待处理' COMMENT '待处理/已完成/不适用',
    na_reason VARCHAR(256) COMMENT '不适用原因（选不适用必填）',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    KEY idx_off (off_id)
);

-- B2 转正评估项（权重固定 40/30/20/10）
CREATE TABLE IF NOT EXISTS reg_eval_item (
    id BIGINT PRIMARY KEY,
    reg_id BIGINT NOT NULL,
    item_name VARCHAR(32) NOT NULL,
    weight INT NOT NULL,
    self_score DECIMAL(3,1) COMMENT '自评分 1-5',
    manager_score DECIMAL(3,1) COMMENT '上级评分 1-5',
    proxy_reason VARCHAR(256) COMMENT '代评原因',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    KEY idx_reg (reg_id)
);

-- B3 多级审批链：单据当前审批步
ALTER TABLE reg_regularization ADD COLUMN current_step INT DEFAULT 0 COMMENT '当前审批步(0未提交)';
ALTER TABLE mv_movement ADD COLUMN current_step INT DEFAULT 0, ADD COLUMN from_dept_id BIGINT, ADD COLUMN to_vacancy INT COMMENT '目标可用缺额快照', ADD COLUMN verify_status VARCHAR(12) DEFAULT '未校验' COMMENT '未校验/校验通过/生效冲突';
ALTER TABLE off_offboarding ADD COLUMN current_step INT DEFAULT 0;

-- B4 需求加签标记
ALTER TABLE recruit_demand ADD COLUMN need_leader TINYINT DEFAULT 0 COMMENT '需中心负责人加签(超编/关键岗)';
