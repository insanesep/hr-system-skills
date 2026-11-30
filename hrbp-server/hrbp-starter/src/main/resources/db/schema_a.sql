-- A 组：系统管理/审批记录/附件中心 + 调度支撑
USE hrbp;

-- 通用审批记录（全单据共享，只增不改）
CREATE TABLE IF NOT EXISTS approval_record (
    id BIGINT PRIMARY KEY,
    biz_type VARCHAR(16) NOT NULL COMMENT '编制/需求/转正/异动/离职/假勤/Offer',
    biz_id BIGINT NOT NULL,
    step_no INT NOT NULL,
    step_name VARCHAR(32) NOT NULL COMMENT '节点名：直接上级/部门负责人/HRBP/中心负责人',
    approver VARCHAR(64),
    action VARCHAR(8) COMMENT '通过/驳回/提交/加签',
    opinion VARCHAR(512),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_biz (biz_type, biz_id)
);

-- 附件中心
CREATE TABLE IF NOT EXISTS sys_attachment (
    id BIGINT PRIMARY KEY,
    biz_type VARCHAR(16) NOT NULL COMMENT '员工档案/合同/人才记录/假勤/简历',
    biz_id BIGINT NOT NULL,
    file_name VARCHAR(128) NOT NULL,
    file_type VARCHAR(16) DEFAULT '其他',
    file_ext VARCHAR(8),
    file_size BIGINT,
    storage_path VARCHAR(512) NOT NULL,
    uploader VARCHAR(64),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    KEY idx_biz (biz_type, biz_id)
);

-- 用户补充：关联员工与部门（数据范围用）
ALTER TABLE sys_user ADD COLUMN emp_id BIGINT COMMENT '关联员工', ADD COLUMN dept_id BIGINT COMMENT '所属部门(一级中心id)';
UPDATE sys_user SET emp_id = 9001, dept_id = 1 WHERE id = 1;
