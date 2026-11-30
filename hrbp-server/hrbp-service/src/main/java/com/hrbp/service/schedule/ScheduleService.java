package com.hrbp.service.schedule;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hrbp.domain.att.entity.AttMonth;
import com.hrbp.domain.att.entity.AttRecord;
import com.hrbp.domain.att.mapper.AttMonthMapper;
import com.hrbp.domain.att.mapper.AttRecordMapper;
import com.hrbp.domain.employee.entity.EmpEmployee;
import com.hrbp.domain.employee.mapper.EmpEmployeeMapper;
import com.hrbp.domain.recruit.entity.RecruitOffer;
import com.hrbp.domain.recruit.mapper.RecruitOfferMapper;
import com.hrbp.service.flow.TalentFlowService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/** 定时调度：异动生效 / Offer 逾期失效 / 合同到期扫描 / 考勤月度汇总生成 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduleService {
    private final TalentFlowService flowService;
    private final RecruitOfferMapper offerMapper;
    private final AttMonthMapper monthMapper;
    private final AttRecordMapper recordMapper;
    private final EmpEmployeeMapper employeeMapper;

    /** 每 5 分钟：异动到期自动生效 */
    @Scheduled(fixedDelay = 5 * 60 * 1000, initialDelay = 60 * 1000)
    public void applyDueMovements() {
        int n = flowService.applyDueMovements();
        if (n > 0) log.info("[调度] 异动到期生效 {} 条", n);
    }

    /** 每小时：Offer 逾期自动失效（有效期次日零点） */
    @Scheduled(fixedDelay = 3600 * 1000, initialDelay = 90 * 1000)
    @Transactional
    public void expireOffers() {
        List<RecruitOffer> due = offerMapper.selectList(new LambdaQueryWrapper<RecruitOffer>()
                .in(RecruitOffer::getOfferStatus, "待发送", "已发送")
                .isNotNull(RecruitOffer::getValidUntil)
                .lt(RecruitOffer::getValidUntil, LocalDate.now()));
        for (RecruitOffer o : due) {
            o.setOfferStatus("已失效");
            offerMapper.updateById(o);
        }
        if (!due.isEmpty()) log.info("[调度] Offer 逾期失效 {} 条", due.size());
    }

    /** 每天 01:00：合同到期扫描 */
    @Scheduled(cron = "0 0 1 * * ?")
    public void expireContracts() {
        int n = flowService.expireDueContracts();
        if (n > 0) log.info("[调度] 合同到期转已到期 {} 条", n);
    }

    /** 每月 1 日 02:00：生成上月考勤月度汇总 */
    @Scheduled(cron = "0 0 2 1 * ?")
    @Transactional
    public void generateMonthSummary() {
        YearMonth ym = YearMonth.now().minusMonths(1);
        String month = ym.toString();
        List<EmpEmployee> employees = employeeMapper.selectList(new LambdaQueryWrapper<EmpEmployee>()
                .eq(EmpEmployee::getEmpStatus, "在职"));
        int created = 0;
        for (EmpEmployee emp : employees) {
            Long exist = monthMapper.selectCount(new LambdaQueryWrapper<AttMonth>()
                    .eq(AttMonth::getEmpId, emp.getId()).eq(AttMonth::getMonth, month));
            if (exist > 0) continue;
            List<AttRecord> records = recordMapper.selectList(new LambdaQueryWrapper<AttRecord>()
                    .eq(AttRecord::getEmpId, emp.getId())
                    .likeRight(AttRecord::getAttDate, month));
            AttMonth am = new AttMonth();
            am.setEmpId(emp.getId());
            am.setEmpName(emp.getEmpName());
            am.setMonth(month);
            int workdays = ym.lengthOfMonth();
            am.setShouldDays(workdays);
            am.setActualDays((int) records.stream().filter(r -> !"旷工".equals(r.getDayStatus()) && !"休息日".equals(r.getDayStatus())).count());
            am.setLateCount((int) records.stream().filter(r -> "迟到".equals(r.getDayStatus())).count());
            am.setEarlyCount((int) records.stream().filter(r -> "早退".equals(r.getDayStatus())).count());
            am.setMissCount((int) records.stream().filter(r -> "缺卡".equals(r.getDayStatus())).count());
            am.setAbsentCount((int) records.stream().filter(r -> "旷工".equals(r.getDayStatus())).count());
            am.setLeaveHours(java.math.BigDecimal.ZERO);
            am.setOvertimeHours(java.math.BigDecimal.ZERO);
            am.setStatus("待确认");
            monthMapper.insert(am);
            created++;
        }
        log.info("[调度] 生成 {} 月度考勤汇总 {} 条", month, created);
    }
}
