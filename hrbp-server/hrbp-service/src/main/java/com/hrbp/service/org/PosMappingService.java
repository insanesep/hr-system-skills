package com.hrbp.service.org;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hrbp.common.core.BizException;
import com.hrbp.common.core.PageResult;
import com.hrbp.domain.employee.entity.EmpEmployee;
import com.hrbp.domain.employee.mapper.EmpEmployeeMapper;
import com.hrbp.domain.org.entity.OrgJobFamily;
import com.hrbp.domain.org.entity.OrgJobLevel;
import com.hrbp.domain.org.entity.OrgPosition;
import com.hrbp.domain.org.entity.PosMapping;
import com.hrbp.domain.org.mapper.OrgJobFamilyMapper;
import com.hrbp.domain.org.mapper.OrgJobLevelMapper;
import com.hrbp.domain.org.mapper.OrgPositionMapper;
import com.hrbp.domain.org.mapper.PosMappingMapper;
import com.hrbp.service.flow.GrowthEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 岗位映射：员工当前职位 → 标准职位（匹配 6 态 / 切换 5 态） */
@Service
@RequiredArgsConstructor
public class PosMappingService {
    private final PosMappingMapper mappingMapper;
    private final EmpEmployeeMapper employeeMapper;
    private final OrgPositionMapper positionMapper;
    private final OrgJobLevelMapper levelMapper;
    private final OrgJobFamilyMapper familyMapper;
    private final GrowthEventService growthService;

    /** 刷新映射：全量重建（在职员工） */
    @Transactional
    public Map<String, Object> refresh() {
        List<EmpEmployee> employees = employeeMapper.selectList(new LambdaQueryWrapper<EmpEmployee>()
                .eq(EmpEmployee::getEmpStatus, "在职"));
        List<OrgPosition> positions = positionMapper.selectList(new LambdaQueryWrapper<OrgPosition>()
                .eq(OrgPosition::getStatus, "已启用"));
        List<OrgJobLevel> levels = levelMapper.selectList(null);
        List<OrgJobFamily> families = familyMapper.selectList(null);

        int created = 0, updated = 0;
        Map<String, Integer> stats = new HashMap<>();
        for (EmpEmployee emp : employees) {
            OrgPosition std = matchStandard(emp, positions);
            String result = matchResult(emp, std, positions, levels, families);
            PosMapping m = mappingMapper.selectOne(new LambdaQueryWrapper<PosMapping>().eq(PosMapping::getEmpId, emp.getId()));
            boolean isNew = m == null;
            if (isNew) {
                m = new PosMapping();
                m.setSwitchStatus("一致".equals(result) ? "无需切换" : "待处理");
            } else if (!"已切换".equals(m.getSwitchStatus()) && !"已忽略".equals(m.getSwitchStatus())) {
                m.setSwitchStatus("一致".equals(result) ? "无需切换" : "待处理");
            }
            m.setEmpId(emp.getId());
            m.setEmpNo(emp.getEmpNo());
            m.setEmpName(emp.getEmpName());
            m.setCurrentPosition(emp.getPositionName());
            m.setJobLevel(emp.getJobLevel());
            m.setStdPositionId(std == null ? null : std.getId());
            m.setStdPositionName(std == null ? null : std.getPositionName());
            m.setMatchResult(result);
            stats.merge(result, 1, Integer::sum);
            if (isNew) { mappingMapper.insert(m); created++; } else { mappingMapper.updateById(m); updated++; }
        }
        Map<String, Object> r = new HashMap<>();
        r.put("created", created);
        r.put("updated", updated);
        r.put("stats", stats);
        return r;
    }

    /** 匹配标准职位：名称精确一致优先 → 包含模糊 → null */
    private OrgPosition matchStandard(EmpEmployee emp, List<OrgPosition> positions) {
        String cur = emp.getPositionName() == null ? "" : emp.getPositionName().trim();
        for (OrgPosition p : positions) {
            if (p.getPositionName().equals(cur)) return p;
        }
        for (OrgPosition p : positions) {
            if (cur.contains(p.getPositionName()) || p.getPositionName().contains(cur)) return p;
        }
        return null;
    }

    private String matchResult(EmpEmployee emp, OrgPosition std, List<OrgPosition> positions,
                               List<OrgJobLevel> levels, List<OrgJobFamily> families) {
        String cur = emp.getPositionName() == null ? "" : emp.getPositionName();
        if (positions.isEmpty()) return "无法匹配";
        if (std == null) {
            boolean anyFamily = !families.isEmpty();
            return anyFamily ? "无法匹配" : "序列未建设";
        }
        if (std.getPositionName().equals(cur)) {
            // 职级错配：员工职级不在标准职位适用范围内
            OrgJobLevel empLevel = levels.stream().filter(l -> l.getLevelCode().equals(emp.getJobLevel())).findFirst().orElse(null);
            OrgJobLevel min = levels.stream().filter(l -> l.getLevelCode().equals(std.getLevelMin())).findFirst().orElse(null);
            OrgJobLevel max = levels.stream().filter(l -> l.getLevelCode().equals(std.getLevelMax())).findFirst().orElse(null);
            if (empLevel != null && min != null && max != null) {
                if (empLevel.getSeqNo() < min.getSeqNo() || empLevel.getSeqNo() > max.getSeqNo()) {
                    return "职级错配";
                }
            }
            return "一致";
        }
        return "命名不一致";
    }

    public PageResult<PosMapping> page(String matchResult, String switchStatus, String keyword, long pageNum, long pageSize) {
        LambdaQueryWrapper<PosMapping> qw = new LambdaQueryWrapper<>();
        if (matchResult != null && !matchResult.isBlank()) qw.eq(PosMapping::getMatchResult, matchResult);
        if (switchStatus != null && !switchStatus.isBlank()) qw.eq(PosMapping::getSwitchStatus, switchStatus);
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(PosMapping::getEmpName, keyword).or().like(PosMapping::getCurrentPosition, keyword));
        }
        qw.orderByAsc(PosMapping::getId);
        return PageResult.of(mappingMapper.selectPage(new Page<>(pageNum, pageSize), qw));
    }

    public Map<String, Object> stats() {
        List<PosMapping> all = mappingMapper.selectList(null);
        Map<String, Object> m = new HashMap<>();
        m.put("total", all.size());
        m.put("一致", all.stream().filter(x -> "一致".equals(x.getMatchResult())).count());
        m.put("命名不一致", all.stream().filter(x -> "命名不一致".equals(x.getMatchResult())).count());
        m.put("职级错配", all.stream().filter(x -> "职级错配".equals(x.getMatchResult())).count());
        m.put("无法匹配", all.stream().filter(x -> "无法匹配".equals(x.getMatchResult())).count());
        m.put("待切换", all.stream().filter(x -> "待处理".equals(x.getSwitchStatus()) || "待切换".equals(x.getSwitchStatus())).count());
        m.put("已切换", all.stream().filter(x -> "已切换".equals(x.getSwitchStatus())).count());
        return m;
    }

    /** 切换：更正员工职位名称为标准职位（不改组织/职级/编制，不产生异动记录），写成长事件 */
    @Transactional
    public void switchPosition(Long id) {
        PosMapping m = mappingMapper.selectById(id);
        if (m == null) throw new BizException("映射不存在");
        if (m.getStdPositionId() == null) throw new BizException("无标准职位可切换");
        EmpEmployee emp = employeeMapper.selectById(m.getEmpId());
        if (emp == null) throw new BizException("员工不存在");
        String oldPosition = emp.getPositionName();
        emp.setPositionName(m.getStdPositionName());
        employeeMapper.updateById(emp);
        growthService.emit(emp.getId(), emp.getEmpNo(), emp.getEmpName(), "岗位信息变更", LocalDate.now(),
                emp.getEmpName() + "岗位信息变更", oldPosition + " → " + m.getStdPositionName(),
                "岗位管理", "MAP-" + id, 1);
        m.setSwitchStatus("已切换");
        m.setMatchResult("一致");
        m.setCurrentPosition(m.getStdPositionName());
        mappingMapper.updateById(m);
    }

    @Transactional
    public void ignore(Long id) {
        PosMapping m = mappingMapper.selectById(id);
        if (m == null) throw new BizException("映射不存在");
        m.setSwitchStatus("已忽略");
        mappingMapper.updateById(m);
    }
}
