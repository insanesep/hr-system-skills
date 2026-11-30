package com.hrbp.service.exporter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hrbp.domain.att.entity.AttMonth;
import com.hrbp.domain.att.mapper.AttMonthMapper;
import com.hrbp.domain.employee.entity.EmpEmployee;
import com.hrbp.domain.employee.mapper.EmpEmployeeMapper;
import com.hrbp.domain.est.entity.EstLine;
import com.hrbp.domain.est.mapper.EstLineMapper;
import com.hrbp.domain.flow.entity.CtrContract;
import com.hrbp.domain.flow.mapper.CtrContractMapper;
import com.hrbp.domain.recruit.entity.RecruitDemand;
import com.hrbp.domain.recruit.mapper.RecruitDemandMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.Function;

/** 台账 CSV 导出 */
@Service
@RequiredArgsConstructor
public class ExportService {
    private final EmpEmployeeMapper employeeMapper;
    private final EstLineMapper estLineMapper;
    private final RecruitDemandMapper demandMapper;
    private final CtrContractMapper contractMapper;
    private final AttMonthMapper monthMapper;

    private String esc(String v) {
        if (v == null) return "";
        String s = String.valueOf(v);
        return s.contains(",") || s.contains("\"") || s.contains("\n") ? "\"" + s.replace("\"", "\"\"") + "\"" : s;
    }

    private String build(String[] headers, List<String[]> rows) {
        StringBuilder sb = new StringBuilder("﻿");
        sb.append(String.join(",", headers)).append("\n");
        for (String[] row : rows) {
            sb.append(String.join(",", java.util.Arrays.stream(row).map(this::esc).toList())).append("\n");
        }
        return sb.toString();
    }

    public String employees() {
        List<EmpEmployee> list = employeeMapper.selectList(new LambdaQueryWrapper<EmpEmployee>().orderByAsc(EmpEmployee::getEmpNo));
        return build(new String[]{"工号", "姓名", "性别", "出生日期", "手机号", "邮箱", "部门id", "职位", "职级", "工作地点", "入职日期", "转正日期", "在职状态"},
                list.stream().map(e -> new String[]{e.getEmpNo(), e.getEmpName(), e.getGender(),
                        str(e.getBirthDate()), e.getPhone(), e.getEmail(), str(e.getDeptId()), e.getPositionName(),
                        e.getJobLevel(), e.getWorkLocation(), str(e.getHireDate()), str(e.getRegularDate()), e.getEmpStatus()}).toList());
    }

    public String establishment() {
        List<EstLine> list = estLineMapper.selectList(null);
        Function<EstLine, Integer> vacancy = l -> (l.getQuota() == null ? 0 : l.getQuota()) - (l.getIncumbent() == null ? 0 : l.getIncumbent()) - (l.getRecruitHold() == null ? 0 : l.getRecruitHold());
        return build(new String[]{"编制编号", "计划", "年度", "组织", "职位", "职级", "用工形式", "编制数", "在编", "占用", "可用缺额", "状态"},
                list.stream().map(l -> new String[]{l.getEstNo(), l.getEstPlanType(), str(l.getYear()),
                        String.join("/", l.getDeptLv1() == null ? "" : l.getDeptLv1(), l.getDeptLv2() == null ? "" : l.getDeptLv2(), l.getDeptLv3() == null ? "" : l.getDeptLv3()),
                        l.getPositionName(), l.getJobLevel(), l.getEmpType(), str(l.getQuota()), str(l.getIncumbent()), str(l.getRecruitHold()), str(vacancy.apply(l)), l.getEstStatus()}).toList());
    }

    public String demands() {
        List<RecruitDemand> list = demandMapper.selectList(null);
        return build(new String[]{"需求编号", "季度", "组织", "职位", "职级", "类别", "用工形式", "需求人数", "到岗", "已发Offer", "已接受", "状态", "期望到岗", "终面人", "负责人"},
                list.stream().map(d -> new String[]{d.getDemandNo(), d.getRecruitQuarter(), d.getDeptPath(), d.getPositionName(),
                        d.getJobLevel(), d.getJobCategory(), d.getEmpType(), str(d.getHeadcount()), str(d.getArrived()), str(d.getOffered()), str(d.getAccepted()),
                        d.getDemandStatus(), str(d.getExpectDate()), d.getFinalInterviewer(), d.getRecruitOwner()}).toList());
    }

    public String contracts() {
        List<CtrContract> list = contractMapper.selectList(null);
        return build(new String[]{"合同编号", "姓名", "类型", "签订日期", "生效日期", "到期日期", "状态", "来源类型", "负责人", "电子签编号"},
                list.stream().map(c -> new String[]{c.getContractNo(), c.getEmpName(), c.getContractType(), str(c.getSignDate()),
                        str(c.getStartDate()), str(c.getEndDate()), c.getStatus(), c.getSourceType(), c.getOwner(), c.getEsignNo()}).toList());
    }

    public String attendanceMonth(String month) {
        List<AttMonth> list = monthMapper.selectList(new LambdaQueryWrapper<AttMonth>()
                .eq(month != null && !month.isBlank(), AttMonth::getMonth, month));
        return build(new String[]{"姓名", "月份", "应出勤", "实际出勤", "迟到", "早退", "缺卡", "旷工", "请假(h)", "加班(h)", "状态"},
                list.stream().map(m -> new String[]{m.getEmpName(), m.getMonth(), str(m.getShouldDays()), str(m.getActualDays()),
                        str(m.getLateCount()), str(m.getEarlyCount()), str(m.getMissCount()), str(m.getAbsentCount()),
                        str(m.getLeaveHours()), str(m.getOvertimeHours()), m.getStatus()}).toList());
    }

    private String str(Object v) {
        return v == null ? "" : String.valueOf(v);
    }
}
