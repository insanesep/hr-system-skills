-- A 组种子：系统管理菜单 + 演示用户 + 按钮权限码
USE hrbp;

-- 系统管理一级菜单
INSERT INTO sys_menu (id, parent_id, menu_name, menu_type, path, icon, perm_code, sort, status) VALUES
(500, 0, '系统管理', 'M', '/system', 'Setting', NULL, 9, 1),
(501, 500, '用户管理', 'C', '/system/users', 'User', 'MENU:SYS:USER', 1, 1),
(502, 500, '角色管理', 'C', '/system/roles', 'Avatar', 'MENU:SYS:ROLE', 2, 1),
(503, 500, '菜单权限', 'C', '/system/menus', 'Key', 'MENU:SYS:MENU', 3, 1)
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = VALUES(parent_id), path = VALUES(path), icon = VALUES(icon);

-- 按钮权限码（B 类，挂在对应菜单下）
INSERT INTO sys_menu (id, parent_id, menu_name, menu_type, path, icon, perm_code, sort, status) VALUES
(2001, 201, '查看明细', 'B', NULL, NULL, 'BTN:HR_EMPLOYEE:DETAIL', 1, 1),
(2002, 201, '附件预览', 'B', NULL, NULL, 'BTN:HR_EMPLOYEE:ATTACHMENT_PREVIEW', 2, 1),
(2301, 301, '新增部门', 'B', NULL, NULL, 'BTN:HR_DEPARTMENT:CREATE', 1, 1),
(2302, 301, '编辑部门', 'B', NULL, NULL, 'BTN:HR_DEPARTMENT:EDIT', 2, 1),
(2303, 301, '删除部门', 'B', NULL, NULL, 'BTN:HR_DEPARTMENT:DELETE', 3, 1),
(2304, 301, '启停部门', 'B', NULL, NULL, 'BTN:HR_DEPARTMENT:STATUS', 4, 1),
(2305, 301, '拖拽部门', 'B', NULL, NULL, 'BTN:HR_DEPARTMENT:DRAG', 5, 1),
(2306, 303, '新增编制', 'B', NULL, NULL, 'BTN:HR_ESTABLISHMENT:CREATE', 1, 1),
(2307, 303, '调整编制', 'B', NULL, NULL, 'BTN:HR_ESTABLISHMENT:ADJUST', 2, 1),
(2308, 303, '编制审批', 'B', NULL, NULL, 'BTN:HR_ESTABLISHMENT:APPROVE', 3, 1),
(2401, 402, '新建需求', 'B', NULL, NULL, 'BTN:HR_RECRUIT_DEMAND:CREATE', 1, 1),
(2402, 402, '需求审批', 'B', NULL, NULL, 'BTN:HR_RECRUIT_DEMAND:APPROVE', 2, 1),
(2403, 402, '关闭需求', 'B', NULL, NULL, 'BTN:HR_RECRUIT_DEMAND:CLOSE', 3, 1),
(2404, 402, '需求授权', 'B', NULL, NULL, 'BTN:HR_RECRUIT_DEMAND:GRANT', 4, 1),
(2501, 501, '新增用户', 'B', NULL, NULL, 'BTN:SYS_USER:CREATE', 1, 1),
(2502, 501, '分配角色', 'B', NULL, NULL, 'BTN:SYS_USER:ASSIGN', 2, 1),
(2503, 502, '角色授权', 'B', NULL, NULL, 'BTN:SYS_ROLE:GRANT', 1, 1)
ON DUPLICATE KEY UPDATE perm_code = VALUES(perm_code);

-- 演示用户（密码均为 admin123 的 BCrypt，复用 admin 的哈希）
INSERT INTO sys_user (id, username, password, real_name, status, emp_id, dept_id) VALUES
(2, 'liuyang', '$2y$10$aKU7uVJ75gqA1HuvMB3bi.c9rVRm0rWc7urQZhgHS63I5u6ytLFTC', '刘洋', 1, 9006, 13),
(3, 'lina', '$2y$10$aKU7uVJ75gqA1HuvMB3bi.c9rVRm0rWc7urQZhgHS63I5u6ytLFTC', '李娜', 1, 9002, 11),
(4, 'wangqiang', '$2y$10$aKU7uVJ75gqA1HuvMB3bi.c9rVRm0rWc7urQZhgHS63I5u6ytLFTC', '王强', 1, 9003, 111)
ON DUPLICATE KEY UPDATE real_name = VALUES(real_name);

-- 角色绑定：刘洋=HRBP、李娜=部门负责人、王强=直接上级
INSERT INTO sys_user_role (id, user_id, role_id) VALUES
(21, 2, 2),(22, 3, 4),(23, 4, 5)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- 角色-菜单授权：HRBP 全 HR 菜单（不含系统管理），部门负责人/直接上级只读主菜单
INSERT INTO sys_role_menu (id, role_id, menu_id)
SELECT 2000 + m.id, 2, m.id FROM sys_menu m WHERE m.menu_type IN ('M','C') AND m.id < 500
ON DUPLICATE KEY UPDATE menu_id = VALUES(menu_id);
INSERT INTO sys_role_menu (id, role_id, menu_id)
SELECT 3000 + m.id, 4, m.id FROM sys_menu m WHERE m.menu_type IN ('M','C') AND m.id IN (100,200,201,203,300,301,302,303,416)
ON DUPLICATE KEY UPDATE menu_id = VALUES(menu_id);
INSERT INTO sys_role_menu (id, role_id, menu_id)
SELECT 4000 + m.id, 5, m.id FROM sys_menu m WHERE m.menu_type IN ('M','C') AND m.id IN (100,200,201,203,400,405,406,409,410,411,412,413)
ON DUPLICATE KEY UPDATE menu_id = VALUES(menu_id);
