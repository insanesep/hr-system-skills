-- C 组种子
USE hrbp;

INSERT INTO att_shift (id, shift_name, work_start, work_end, check_times, flexible_minutes, cross_day) VALUES
(9501,'标准班','09:00:00','18:00:00',2,0,0),
(9502,'弹性班','10:00:00','19:00:00',2,30,0),
(9503,'研发晚班','14:00:00','23:00:00',2,0,0)
ON DUPLICATE KEY UPDATE shift_name = VALUES(shift_name);

INSERT INTO att_group (id, group_name, org_scope, shift_id, late_tolerance, confirm_deadline) VALUES
(9551,'总部考勤组','全公司',9501,10,5),
(9552,'研发考勤组','产品研发中心',9502,15,5)
ON DUPLICATE KEY UPDATE group_name = VALUES(group_name);

INSERT INTO att_holiday (id, holiday_date, holiday_name, holiday_type) VALUES
(9601,'2026-01-01','元旦','节假日'),
(9602,'2026-02-17','春节-初一','节假日'),
(9603,'2026-02-18','春节-初二','节假日'),
(9604,'2026-02-19','春节-初三','节假日'),
(9605,'2026-04-05','清明节','节假日'),
(9606,'2026-05-01','劳动节','节假日'),
(9607,'2026-05-31','端午节','节假日'),
(9608,'2026-10-01','国庆节-首日','节假日'),
(9609,'2026-10-02','国庆节-次日','节假日'),
(9610,'2026-02-07','春节调休工作日','调休工作日')
ON DUPLICATE KEY UPDATE holiday_name = VALUES(holiday_name);

-- 考勤异常种子（与 att_record 数据对齐）
INSERT INTO att_exception (id, emp_id, emp_name, att_date, exception_type, status) VALUES
(9651,9002,'李娜','2026-11-23','迟到','待处理'),
(9652,9002,'李娜','2026-11-24','缺卡','待处理')
ON DUPLICATE KEY UPDATE status = VALUES(status);
