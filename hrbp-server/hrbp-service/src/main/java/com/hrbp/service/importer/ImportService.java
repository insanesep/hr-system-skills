package com.hrbp.service.importer;

import cn.hutool.poi.excel.ExcelReader;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hrbp.common.core.BizException;
import com.hrbp.domain.est.entity.EstLine;
import com.hrbp.domain.est.mapper.EstLineMapper;
import com.hrbp.domain.recruit.entity.RecruitDemand;
import com.hrbp.domain.recruit.mapper.RecruitDemandMapper;
import com.hrbp.service.att.AttendanceService;
import com.hrbp.service.est.EstablishmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Excel/CSV 批量导入：编制台账 / 招聘需求 / 打卡记录 */
@Service
@RequiredArgsConstructor
public class ImportService {
    private final EstablishmentService estService;
    private final EstLineMapper estLineMapper;
    private final RecruitDemandMapper demandMapper;
    private final AttendanceService attendanceService;
    private final com.hrbp.domain.employee.mapper.EmpEmployeeMapper empMapper;

    /** 解析上传文件为行数据（首行为表头，跳过） */
    private List<String[]> readRows(MultipartFile file) {
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        try {
            if (name.endsWith(".xlsx") || name.endsWith(".xls")) {
                ExcelReader reader = new ExcelReader(file.getInputStream(), 0);
                List<List<Object>> objects = reader.read();
                List<String[]> rows = new ArrayList<>();
                boolean header = true;
                for (List<Object> cells : objects) {
                    if (header) { header = false; continue; }
                    rows.add(cells.stream().map(c -> c == null ? "" : String.valueOf(c)).toArray(String[]::new));
                }
                return rows;
            }
            // CSV
            List<String[]> rows = new ArrayList<>();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                boolean header = true;
                while ((line = br.readLine()) != null) {
                    if (line.startsWith("﻿")) line = line.substring(1);
                    if (header) { header = false; continue; }
                    if (line.isBlank()) continue;
                    rows.add(line.split(",", -1));
                }
            }
            return rows;
        } catch (Exception e) {
            throw new BizException("文件解析失败：" + e.getMessage());
        }
    }

    /** 编制导入：编制计划,年度,组织(L1/L2/L3),职位,职级,用工形式,数量,开始日期,结束日期 */
    @Transactional
    public Map<String, Object> importEst(MultipartFile file) {
        List<String[]> rows = readRows(file);
        List<Map<String, Object>> failures = new ArrayList<>();
        int success = 0;
        for (int i = 0; i < rows.size(); i++) {
            String[] c = rows.get(i);
            try {
                if (c.length < 9) throw new BizException("列数不足（需 9 列）");
                EstLine line = new EstLine();
                line.setEstPlanType(c[0].trim());
                line.setYear(Integer.parseInt(c[1].trim()));
                line.setDeptLv1(c[2].trim());
                line.setDeptLv2(c[3].trim());
                line.setDeptLv3(c[4].trim());
                line.setPositionName(c[5].trim());
                line.setJobLevel(c[6].trim());
                line.setEmpType(c[7].trim());
                line.setQuota(Integer.parseInt(c[8].trim()));
                line.setDeptId(1L);
                line.setStartDate(LocalDate.parse(c.length > 9 ? c[9].trim() : line.getYear() + "-01-01"));
                line.setEndDate(LocalDate.parse(c.length > 10 ? c[10].trim() : line.getYear() + "-12-31"));
                line.setSource("批量导入");
                estService.create(line);
                success++;
            } catch (Exception e) {
                Map<String, Object> f = new LinkedHashMap<String, Object>();
                f.put("rowNo", i + 2);
                f.put("reason", e.getMessage());
                failures.add(f);
            }
        }
        return report(rows.size(), success, failures);
    }

    /** 需求导入：组织路径,职位,职级,岗位类别,用工形式,需求人数,招聘季度,期望到岗,业务终面人,招聘负责人 */
    @Transactional
    public Map<String, Object> importDemand(MultipartFile file) {
        List<String[]> rows = readRows(file);
        List<Map<String, Object>> failures = new ArrayList<>();
        int success = 0;
        for (int i = 0; i < rows.size(); i++) {
            String[] c = rows.get(i);
            try {
                if (c.length < 10) throw new BizException("列数不足（需 10 列）");
                RecruitDemand d = new RecruitDemand();
                d.setDeptPath(c[0].trim());
                d.setPositionName(c[1].trim());
                d.setJobLevel(c[2].trim());
                d.setJobCategory(c[3].trim());
                d.setEmpType(c[4].trim());
                d.setHeadcount(Integer.parseInt(c[5].trim()));
                d.setRecruitQuarter(c[6].trim());
                d.setExpectDate(LocalDate.parse(c[7].trim()));
                d.setFinalInterviewer(c[8].trim());
                d.setRecruitOwner(c[9].trim());
                d.setDeptId(1L);
                d.setDemandNo("XQ-" + LocalDate.now().getYear() + "-IMP" + (System.currentTimeMillis() % 10000));
                d.setDemandStatus("草稿");
                d.setArrived(0);
                d.setOffered(0);
                d.setAccepted(0);
                d.setInTransit(0);
                demandMapper.insert(d);
                success++;
            } catch (Exception e) {
                Map<String, Object> f = new LinkedHashMap<String, Object>();
                f.put("rowNo", i + 2);
                f.put("reason", e.getMessage());
                failures.add(f);
            }
        }
        return report(rows.size(), success, failures);
    }

    /** 打卡导入：工号,姓名,日期,上班打卡(HH:mm),下班打卡(HH:mm) */
    @Transactional
    public Map<String, Object> importPunch(MultipartFile file) {
        List<String[]> rows = readRows(file);
        List<Map<String, Object>> failures = new ArrayList<>();
        int success = 0;
        for (int i = 0; i < rows.size(); i++) {
            String[] c = rows.get(i);
            try {
                if (c.length < 5) throw new BizException("列数不足（需 5 列）");
                com.hrbp.domain.employee.entity.EmpEmployee emp = empMapper.selectOne(
                        new LambdaQueryWrapper<com.hrbp.domain.employee.entity.EmpEmployee>()
                                .eq(com.hrbp.domain.employee.entity.EmpEmployee::getEmpNo, c[0].trim()));
                if (emp == null) throw new BizException("工号不存在：" + c[0].trim());
                attendanceService.punch(emp.getId(), emp.getEmpName(), LocalDate.parse(c[2].trim()), c[3].trim(), c[4].trim());
                success++;
            } catch (Exception e) {
                Map<String, Object> f = new LinkedHashMap<String, Object>();
                f.put("rowNo", i + 2);
                f.put("reason", e.getMessage());
                failures.add(f);
            }
        }
        return report(rows.size(), success, failures);
    }

    private Map<String, Object> report(int total, int success, List<Map<String, Object>> failures) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("total", total);
        m.put("success", success);
        m.put("failCount", failures.size());
        m.put("failures", failures);
        return m;
    }
}
