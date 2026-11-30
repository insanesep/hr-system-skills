package com.hrbp.service.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hrbp.common.core.BizException;
import com.hrbp.common.core.PageResult;
import com.hrbp.common.security.UserContext;
import com.hrbp.domain.employee.entity.EmpEmployee;
import com.hrbp.domain.employee.entity.EmpJobRecord;
import com.hrbp.domain.employee.mapper.EmpEmployeeMapper;
import com.hrbp.domain.employee.mapper.EmpJobRecordMapper;
import com.hrbp.domain.est.entity.EstIncumbent;
import com.hrbp.domain.est.entity.EstLine;
import com.hrbp.domain.est.mapper.EstIncumbentMapper;
import com.hrbp.domain.est.mapper.EstLineMapper;
import com.hrbp.domain.recruit.entity.RecruitApplication;
import com.hrbp.domain.recruit.entity.RecruitJob;
import com.hrbp.domain.recruit.entity.RecruitOffer;
import com.hrbp.domain.recruit.entity.RecruitDemand;
import com.hrbp.domain.recruit.mapper.RecruitApplicationMapper;
import com.hrbp.domain.recruit.mapper.RecruitDemandMapper;
import com.hrbp.domain.recruit.mapper.RecruitJobMapper;
import com.hrbp.domain.recruit.mapper.RecruitOfferMapper;
import com.hrbp.domain.flow.entity.*;
import com.hrbp.domain.flow.mapper.*;
import com.hrbp.domain.org.entity.OrgDepartment;
import com.hrbp.domain.org.mapper.OrgDepartmentMapper;
import com.hrbp.service.sys.SystemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 入转调离单据链路服务（含多级审批链/交接清单/评估表/生效校验） */
@Service
@RequiredArgsConstructor
public class TalentFlowService {
    private final ObOnboardingMapper onboardingMapper;
    private final RegRegularizationMapper regMapper;
    private final RegEvalItemMapper evalItemMapper;
    private final MvMovementMapper movementMapper;
    private final OffOffboardingMapper offboardingMapper;
    private final OffHandoverItemMapper handoverItemMapper;
    private final CtrContractMapper contractMapper;
    private final EmpEmployeeMapper employeeMapper;
    private final EmpJobRecordMapper jobRecordMapper;
    private final EstLineMapper estLineMapper;
    private final EstIncumbentMapper estIncumbentMapper;
    private final RecruitOfferMapper offerMapper;
    private final RecruitApplicationMapper applicationMapper;
    private final RecruitJobMapper jobMapper;
    private final RecruitDemandMapper demandMapper;
    private final OrgDepartmentMapper departmentMapper;
    private final GrowthEventService growthService;
    private final SystemService systemService;

    private static final String[] BASE_STEPS = {"直接上级", "部门负责人", "HRBP"};
    private static final String LEADER_STEP = "中心负责人";

    // ==================== 审批链工具 ====================
    private List<String> chainOf(String biz, boolean needLeader) {
        List<String> steps = new ArrayList<>(List.of(BASE_STEPS));
        if (needLeader) steps.add(LEADER_STEP);
        return steps;
    }

    /** 返回审批链状态视图 */
    public List<Map<String, Object>> approvalSteps(String bizType, Long bizId, int currentStep, String docStatus) {
        List<String> steps = chainOf(bizType, inferNeedLeader(bizType, bizId));
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i < steps.size(); i++) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("stepNo", i + 1);
            m.put("stepName", steps.get(i));
            String state;
            if ("已驳回".equals(docStatus) || "未通过".equals(docStatus)) {
                state = i + 1 < currentStep ? "已通过" : (i + 1 == currentStep ? "已驳回" : "待审批");
            } else if ("草稿".equals(docStatus)) {
                state = "待审批";
            } else if ("已转正".equals(docStatus) || "已生效".equals(docStatus) || "已离职".equals(docStatus)
                    || "招聘中".equals(docStatus) || "生效中".equals(docStatus) || "已延期".equals(docStatus)) {
                state = "已通过";
            } else {
                state = i + 1 < currentStep ? "已通过" : (i + 1 == currentStep ? "审批中" : "待审批");
            }
            m.put("state", state);
            result.add(m);
        }
        return result;
    }

    private boolean inferNeedLeader(String bizType, Long bizId) {
        switch (bizType) {
            case "转正" -> {
                RegRegularization r = regMapper.selectById(bizId);
                if (r == null) return false;
                boolean managerLevel = r.getJobLevel() != null && r.getJobLevel().startsWith("M");
                boolean early = "提前".equals(r.getRegType());
                return managerLevel || early;
            }
            case "异动" -> {
                MvMovement m = movementMapper.selectById(bizId);
                if (m == null) return false;
                boolean promotion = "晋升".equals(m.getMvType()) || "降职".equals(m.getMvType());
                boolean managerLevel = m.getToLevel() != null && m.getToLevel().startsWith("M");
                boolean over = m.getToVacancy() != null && m.getToVacancy() < 0;
                return promotion || managerLevel || over;
            }
            case "离职" -> {
                OffOffboarding o = offboardingMapper.selectById(bizId);
                if (o == null) return false;
                EmpEmployee emp = employeeMapper.selectById(o.getEmpId());
                boolean managerLevel = emp != null && emp.getJobLevel() != null && emp.getJobLevel().startsWith("M");
                boolean special = "协商一致".equals(o.getOffType()) || "公司单方".equals(o.getOffType());
                return managerLevel || special;
            }
            default -> {
                return false;
            }
        }
    }

    // ==================== 入职 ====================
    public PageResult<ObOnboarding> onboardingPage(String docStatus, String keyword, long pageNum, long pageSize) {
        LambdaQueryWrapper<ObOnboarding> qw = new LambdaQueryWrapper<>();
        if (docStatus != null && !docStatus.isBlank()) qw.eq(ObOnboarding::getDocStatus, docStatus);
        if (keyword != null && !keyword.isBlank()) qw.like(ObOnboarding::getEmpName, keyword);
        qw.orderByAsc(ObOnboarding::getPlanDate);
        return PageResult.of(onboardingMapper.selectPage(new Page<>(pageNum, pageSize), qw));
    }

    @Transactional
    public void confirmOnboarding(Long id) {
        ObOnboarding ob = mustGetOnboarding(id);
        if (!"待入职".equals(ob.getDocStatus())) throw new BizException("当前状态不可确认入职");
        if (ob.getPlanDate().isAfter(LocalDate.now())) throw new BizException("计划入职日期未到");
        if (!"已提交".equals(ob.getCollectStatus())) throw new BizException("信息采集未提交");
        if (!"已交齐".equals(ob.getMaterialStatus())) throw new BizException("入职材料未交齐");

        EmpEmployee emp = new EmpEmployee();
        emp.setEmpNo(nextEmpNo());
        emp.setEmpName(ob.getEmpName());
        emp.setPhone(ob.getPhone());
        emp.setDeptId(ob.getDeptId());
        emp.setPositionName(ob.getPositionName());
        emp.setJobLevel(ob.getJobLevel());
        emp.setHireDate(LocalDate.now());
        emp.setEmpStatus("在职");
        employeeMapper.insert(emp);

        EmpJobRecord rec = new EmpJobRecord();
        rec.setEmpId(emp.getId());
        rec.setDeptId(ob.getDeptId());
        rec.setDeptName(ob.getDeptName());
        rec.setPositionName(ob.getPositionName());
        rec.setRecordType("新入职");
        rec.setStartDate(LocalDate.now());
        rec.setIsCurrent(1);
        jobRecordMapper.insert(rec);

        CtrContract ctr = new CtrContract();
        ctr.setContractNo("HT-" + LocalDate.now().getYear() + "-" + emp.getEmpNo() + "-01");
        ctr.setEmpId(emp.getId());
        ctr.setEmpName(emp.getEmpName());
        ctr.setContractType("固定期限");
        ctr.setStartDate(LocalDate.now());
        ctr.setEndDate(LocalDate.now().plusYears(3).minusDays(1));
        ctr.setStatus("待签订");
        ctr.setSourceType("入职生成");
        contractMapper.insert(ctr);

        RegRegularization reg = new RegRegularization();
        reg.setRegNo(nextNo("RG"));
        reg.setOnboardNo(ob.getOnboardNo());
        reg.setEmpId(emp.getId());
        reg.setEmpName(emp.getEmpName());
        reg.setDeptName(ob.getDeptName());
        reg.setPositionName(ob.getPositionName());
        reg.setJobLevel(ob.getJobLevel());
        reg.setTrialStart(LocalDate.now());
        reg.setTrialEnd(LocalDate.now().plusMonths(3));
        reg.setTrialMonths(3);
        reg.setDocStatus("待评估");
        reg.setCurrentStep(0);
        regMapper.insert(reg);
        createDefaultEvalItems(reg.getId());

        growthService.emit(emp.getId(), emp.getEmpNo(), emp.getEmpName(), "入职", LocalDate.now(),
                ob.getEmpName() + "入职", "入职" + ob.getDeptName() + "，" + ob.getPositionName() + " " + ob.getJobLevel(),
                "入职管理", ob.getOnboardNo(), 1);

        ob.setDocStatus("已入职");
        ob.setOnboardResult("已到岗");
        ob.setActualDate(LocalDate.now());
        ob.setEmpId(emp.getId());
        onboardingMapper.updateById(ob);

        // 到岗核销链路：Offer 接受 → 确认入职 → 需求已到岗+1、投递已入职、Offer已入职、职位在招-1、编制在编+1(待编制确认)
        if (ob.getOfferId() != null) {
            RecruitOffer offer = offerMapper.selectById(ob.getOfferId());
            if (offer != null) {
                offer.setOfferStatus("已入职");
                offerMapper.updateById(offer);
                RecruitApplication app = applicationMapper.selectById(offer.getApplicationId());
                if (app != null) {
                    app.setApplyStatus("已入职");
                    app.setIsHired(1);
                    app.setActualLevel(ob.getJobLevel());
                    applicationMapper.updateById(app);
                    // 需求已到岗 +1
                    RecruitDemand demand = demandMapper.selectById(app.getDemandId());
                    if (demand != null) {
                        demand.setArrived((demand.getArrived() == null ? 0 : demand.getArrived()) + 1);
                        // 到岗数到齐自动完成
                        if (demand.getArrived() >= demand.getHeadcount()) {
                            demand.setDemandStatus("已完成");
                        }
                        demandMapper.updateById(demand);
                        // 职位在招 -1 / 已入职 +1
                        RecruitJob job = jobMapper.selectById(app.getJobId());
                        if (job != null) {
                            job.setHired((job.getHired() == null ? 0 : job.getHired()) + 1);
                            if (job.getHired() >= job.getHeadcount()) {
                                job.setJobStatus("已关闭");
                            }
                            jobMapper.updateById(job);
                        }
                        // 编制在编 +1（待编制确认），占用 -1
                        if (demand.getEstLineId() != null) {
                            EstLine line = estLineMapper.selectById(demand.getEstLineId());
                            if (line != null) {
                                EstIncumbent inc = new EstIncumbent();
                                inc.setEstLineId(line.getId());
                                inc.setEmpId(emp.getId());
                                inc.setEmpNo(emp.getEmpNo());
                                inc.setEmpName(emp.getEmpName());
                                inc.setSource("招聘入职");
                                inc.setConfirmStatus("待编制确认");
                                estIncumbentMapper.insert(inc);
                                line.setIncumbent((line.getIncumbent() == null ? 0 : line.getIncumbent()) + 1);
                                line.setRecruitHold(Math.max(0, (line.getRecruitHold() == null ? 0 : line.getRecruitHold()) - 1));
                                estLineMapper.updateById(line);
                            }
                        }
                    }
                }
            }
        }
    }

    @Transactional
    public void absentOnboarding(Long id, String reason) {
        ObOnboarding ob = mustGetOnboarding(id);
        if (!"待入职".equals(ob.getDocStatus())) throw new BizException("当前状态不可标记");
        ob.setDocStatus("未到岗");
        ob.setOnboardResult("未到岗");
        ob.setRemark(reason);
        onboardingMapper.updateById(ob);
    }

    @Transactional
    public ObOnboarding createOnboarding(ObOnboarding ob) {
        ob.setOnboardNo(nextNo("OB"));
        ob.setDocStatus("待入职");
        ob.setOnboardResult("待到岗");
        if (ob.getCollectStatus() == null) ob.setCollectStatus("未发送");
        if (ob.getMaterialStatus() == null) ob.setMaterialStatus("未提交");
        onboardingMapper.insert(ob);
        return ob;
    }

    // ==================== 转正 ====================
    public PageResult<RegRegularization> regPage(String docStatus, String keyword, long pageNum, long pageSize) {
        LambdaQueryWrapper<RegRegularization> qw = new LambdaQueryWrapper<>();
        if (docStatus != null && !docStatus.isBlank()) qw.eq(RegRegularization::getDocStatus, docStatus);
        if (keyword != null && !keyword.isBlank()) qw.like(RegRegularization::getEmpName, keyword);
        qw.orderByAsc(RegRegularization::getTrialEnd);
        return PageResult.of(regMapper.selectPage(new Page<>(pageNum, pageSize), qw));
    }

    /** 默认 4 评估项：工作业绩40/专业能力30/协作与价值观20/出勤与纪律10 */
    private void createDefaultEvalItems(Long regId) {
        String[][] items = {{"工作业绩", "40"}, {"专业能力", "30"}, {"协作与价值观", "20"}, {"出勤与纪律", "10"}};
        for (String[] it : items) {
            RegEvalItem item = new RegEvalItem();
            item.setRegId(regId);
            item.setItemName(it[0]);
            item.setWeight(Integer.parseInt(it[1]));
            evalItemMapper.insert(item);
        }
    }

    public List<RegEvalItem> evalItems(Long regId) {
        // 存量单据无评估项时自动补齐默认 4 项（读路径补齐，避免提交时回滚）
        if (evalItemMapper.selectCount(new LambdaQueryWrapper<RegEvalItem>().eq(RegEvalItem::getRegId, regId)) == 0) {
            createDefaultEvalItems(regId);
        }
        return evalItemMapper.selectList(new LambdaQueryWrapper<RegEvalItem>()
                .eq(RegEvalItem::getRegId, regId).orderByDesc(RegEvalItem::getWeight));
    }

    /** 提交评估：4 项自评+上级评分，加权总分（1-5）= Σ(上级评分×权重)/100 */
    @Transactional
    public void submitRegEval(Long regId, List<RegEvalItem> items, String conclusion) {
        RegRegularization reg = mustGetReg(regId);
        if (!"待评估".equals(reg.getDocStatus())) throw new BizException("当前状态不可评估");
        BigDecimal total = BigDecimal.ZERO;
        int weightSum = 0;
        for (RegEvalItem it : items) {
            RegEvalItem db = evalItemMapper.selectById(it.getId());
            if (db == null || !db.getRegId().equals(regId)) throw new BizException("评估项不匹配");
            db.setSelfScore(it.getSelfScore());
            db.setManagerScore(it.getManagerScore());
            db.setProxyReason(it.getProxyReason());
            evalItemMapper.updateById(db);
            if (it.getManagerScore() != null && it.getWeight() != null) {
                total = total.add(it.getManagerScore().multiply(BigDecimal.valueOf(it.getWeight())));
                weightSum += it.getWeight();
            }
        }
        if (weightSum != 100) throw new BizException("评估项权重合计须为 100%");
        BigDecimal weighted = total.divide(BigDecimal.valueOf(100), 1, RoundingMode.HALF_UP);
        reg.setEvalScore(weighted);
        reg.setEvalConclusion(conclusion);
        reg.setDocStatus("待审批");
        reg.setCurrentStep(1);
        regMapper.updateById(reg);
        systemService.recordApproval("转正", regId, 1, "直接上级", currentUser(), "提交",
                "加权总分 " + weighted + "，结论 " + conclusion);
    }

    /** 多级审批：逐步推进，经理级及以上/提前转正加签中心负责人 */
    @Transactional
    public void approveReg(Long id, boolean pass, String opinion) {
        RegRegularization reg = mustGetReg(id);
        if (!"待审批".equals(reg.getDocStatus())) throw new BizException("当前状态不可审批");
        boolean needLeader = inferNeedLeader("转正", id);
        List<String> steps = chainOf("转正", needLeader);
        int step = reg.getCurrentStep() == null ? 1 : reg.getCurrentStep();
        systemService.recordApproval("转正", id, step, steps.get(step - 1), currentUser(), pass ? "通过" : "驳回", opinion);
        if (!pass) {
            reg.setDocStatus("未通过");
            growthService.emit(reg.getEmpId(), null, reg.getEmpName(), "转正未通过", LocalDate.now(),
                    reg.getEmpName() + "试用期未通过", "评估结论不通过", "转正管理", reg.getRegNo(), 1);
        } else if (step < steps.size()) {
            reg.setCurrentStep(step + 1);
        } else {
            if ("通过".equals(reg.getEvalConclusion())) {
                reg.setDocStatus("已转正");
                reg.setActualDate(LocalDate.now());
                EmpEmployee emp = employeeMapper.selectById(reg.getEmpId());
                emp.setRegularDate(LocalDate.now());
                employeeMapper.updateById(emp);
                growthService.emit(reg.getEmpId(), emp.getEmpNo(), reg.getEmpName(), "转正", LocalDate.now(),
                        reg.getEmpName() + "转正", "试用期评估 " + reg.getEvalScore() + " 分，按期转正", "转正管理", reg.getRegNo(), 1);
            } else if ("延期".equals(reg.getEvalConclusion())) {
                if (reg.getTrialMonths() >= 6) throw new BizException("总试用期已达 6 个月上限，不可延期");
                reg.setDocStatus("已延期");
                reg.setTrialEnd(reg.getTrialEnd().plusMonths(2));
                reg.setTrialMonths(reg.getTrialMonths() + 2);
                reg.setCurrentStep(0);
                growthService.emit(reg.getEmpId(), null, reg.getEmpName(), "转正延期", LocalDate.now(),
                        reg.getEmpName() + "转正延期", "试用期延期 2 个月", "转正管理", reg.getRegNo(), 1);
            } else {
                reg.setDocStatus("未通过");
            }
        }
        regMapper.updateById(reg);
    }

    // ==================== 异动 ====================
    public PageResult<MvMovement> movementPage(String docStatus, long pageNum, long pageSize) {
        LambdaQueryWrapper<MvMovement> qw = new LambdaQueryWrapper<>();
        if (docStatus != null && !docStatus.isBlank()) qw.eq(MvMovement::getDocStatus, docStatus);
        qw.orderByDesc(MvMovement::getCreateTime);
        return PageResult.of(movementMapper.selectPage(new Page<>(pageNum, pageSize), qw));
    }

    /** 发起异动：快照原信息 + 目标缺额快照 + 首轮校验 */
    @Transactional
    public MvMovement createMovement(MvMovement mv) {
        EmpEmployee emp = employeeMapper.selectById(mv.getEmpId());
        if (emp == null) throw new BizException("员工不存在");
        if (!"在职".equals(emp.getEmpStatus())) throw new BizException("仅在职员工可发起异动");
        long running = movementMapper.selectCount(new LambdaQueryWrapper<MvMovement>()
                .eq(MvMovement::getEmpId, mv.getEmpId())
                .in(MvMovement::getDocStatus, "草稿", "待审批", "待生效"));
        if (running > 0) throw new BizException("该员工存在进行中的异动单");

        mv.setMvNo(nextNo("MV"));
        mv.setEmpName(emp.getEmpName());
        mv.setFromDeptId(emp.getDeptId());
        OrgDepartment fromDept = emp.getDeptId() == null ? null : departmentMapper.selectById(emp.getDeptId());
        mv.setFromDept(fromDept == null ? null : fromDept.getDeptName());
        mv.setFromPosition(emp.getPositionName());
        mv.setFromLevel(emp.getJobLevel());
        mv.setMvType(judgeMvType(emp.getJobLevel(), mv.getToLevel()));
        mv.setToVacancy(targetVacancy(mv));
        List<String> errors = verifyMovement(mv, false);
        mv.setVerifyStatus(errors.isEmpty() ? "校验通过" : "生效冲突");
        mv.setDocStatus("草稿");
        mv.setCurrentStep(0);
        movementMapper.insert(mv);
        return mv;
    }

    /** 目标编制缺额：按目标部门匹配生效中编制行 */
    private Integer targetVacancy(MvMovement mv) {
        List<EstLine> lines = estLineMapper.selectList(new LambdaQueryWrapper<EstLine>()
                .eq(EstLine::getEstStatus, "生效中")
                .eq(mv.getToDeptId() != null, EstLine::getDeptId, mv.getToDeptId()));
        if (lines.isEmpty()) return null;
        int quota = 0, inc = 0, hold = 0;
        for (EstLine l : lines) {
            quota += l.getQuota() == null ? 0 : l.getQuota();
            inc += l.getIncumbent() == null ? 0 : l.getIncumbent();
            hold += l.getRecruitHold() == null ? 0 : l.getRecruitHold();
        }
        return quota - inc - hold;
    }

    /** 生效校验：目标部门启用 + 缺额为负时需加签（strict 模式阻断生效） */
    private List<String> verifyMovement(MvMovement mv, boolean strict) {
        List<String> errors = new ArrayList<>();
        if (mv.getToDeptId() != null) {
            OrgDepartment dept = departmentMapper.selectById(mv.getToDeptId());
            if (dept == null) errors.add("目标部门不存在");
            else if (dept.getStatus() != null && dept.getStatus() == 0) errors.add("目标部门已停用");
        }
        if (strict && mv.getToVacancy() != null && mv.getToVacancy() < 0) {
            errors.add("目标编制缺额为负（超编），需中心负责人审批后生效");
        }
        return errors;
    }

    @Transactional
    public void submitMovement(Long id) {
        MvMovement mv = mustGetMovement(id);
        if (!"草稿".equals(mv.getDocStatus())) throw new BizException("仅草稿可提交");
        mv.setDocStatus("待审批");
        mv.setCurrentStep(1);
        movementMapper.updateById(mv);
        systemService.recordApproval("异动", id, 1, "原直接上级", currentUser(), "提交", null);
    }

    /** 多级审批：晋升降职/经理级/超编加签中心负责人 */
    @Transactional
    public void approveMovement(Long id, boolean pass, String opinion) {
        MvMovement mv = mustGetMovement(id);
        if (!"待审批".equals(mv.getDocStatus())) throw new BizException("当前状态不可审批");
        boolean needLeader = inferNeedLeader("异动", id);
        List<String> steps = chainOf("异动", needLeader);
        int step = mv.getCurrentStep() == null ? 1 : mv.getCurrentStep();
        systemService.recordApproval("异动", id, step, steps.get(step - 1), currentUser(), pass ? "通过" : "驳回", opinion);
        if (!pass) {
            mv.setDocStatus("已驳回");
        } else if (step < steps.size()) {
            mv.setCurrentStep(step + 1);
        } else {
            if (mv.getEffectiveDate().isAfter(LocalDate.now())) {
                mv.setDocStatus("待生效");
            } else {
                mv.setDocStatus("待生效");
                applyMovement(mv);
            }
        }
        movementMapper.updateById(mv);
    }

    /** 生效执行：生效前二次校验，失败进入生效冲突 */
    @Transactional
    public void applyMovement(MvMovement mv) {
        List<String> errors = verifyMovement(mv, true);
        if (!errors.isEmpty()) {
            mv.setDocStatus("生效冲突");
            mv.setVerifyStatus("生效冲突");
            movementMapper.updateById(mv);
            systemService.recordApproval("异动", mv.getId(), 99, "生效校验", "system", "驳回", String.join("；", errors));
            return;
        }
        EmpEmployee emp = employeeMapper.selectById(mv.getEmpId());
        EmpJobRecord current = jobRecordMapper.selectOne(new LambdaQueryWrapper<EmpJobRecord>()
                .eq(EmpJobRecord::getEmpId, mv.getEmpId()).eq(EmpJobRecord::getIsCurrent, 1));
        if (current != null) {
            current.setIsCurrent(0);
            current.setEndDate(mv.getEffectiveDate().minusDays(1));
            jobRecordMapper.updateById(current);
        }
        EmpJobRecord rec = new EmpJobRecord();
        rec.setEmpId(mv.getEmpId());
        rec.setDeptId(mv.getToDeptId());
        rec.setDeptName(mv.getToDept());
        rec.setPositionName(mv.getToPosition());
        rec.setRecordType(mv.getMvType());
        rec.setStartDate(mv.getEffectiveDate());
        rec.setIsCurrent(1);
        jobRecordMapper.insert(rec);
        emp.setDeptId(mv.getToDeptId());
        emp.setPositionName(mv.getToPosition());
        emp.setJobLevel(mv.getToLevel());
        employeeMapper.updateById(emp);
        growthService.emit(mv.getEmpId(), emp.getEmpNo(), mv.getEmpName(), mv.getMvType(), mv.getEffectiveDate(),
                mv.getEmpName() + mv.getMvType(), mv.getFromPosition() + " " + mv.getFromLevel() + " → " + mv.getToPosition() + " " + mv.getToLevel(),
                "调岗晋升", mv.getMvNo(), 1);
        mv.setVerifyStatus("校验通过");
        mv.setDocStatus("已生效");
        movementMapper.updateById(mv);
    }

    @Transactional
    public int applyDueMovements() {
        List<MvMovement> due = movementMapper.selectList(new LambdaQueryWrapper<MvMovement>()
                .eq(MvMovement::getDocStatus, "待生效")
                .le(MvMovement::getEffectiveDate, LocalDate.now()));
        due.forEach(this::applyMovement);
        return due.size();
    }

    /** 生效冲突单：调整后重新生效 */
    @Transactional
    public void retryApply(Long id) {
        MvMovement mv = mustGetMovement(id);
        if (!"生效冲突".equals(mv.getDocStatus())) throw new BizException("非生效冲突单");
        mv.setDocStatus("待生效");
        applyMovement(mv);
    }

    // ==================== 离职 ====================
    public PageResult<OffOffboarding> offboardingPage(String docStatus, long pageNum, long pageSize) {
        LambdaQueryWrapper<OffOffboarding> qw = new LambdaQueryWrapper<>();
        if (docStatus != null && !docStatus.isBlank()) qw.eq(OffOffboarding::getDocStatus, docStatus);
        qw.orderByDesc(OffOffboarding::getCreateTime);
        return PageResult.of(offboardingMapper.selectPage(new Page<>(pageNum, pageSize), qw));
    }

    @Transactional
    public OffOffboarding createOffboarding(OffOffboarding off) {
        EmpEmployee emp = employeeMapper.selectById(off.getEmpId());
        if (emp == null || !"在职".equals(emp.getEmpStatus())) throw new BizException("仅在职员工可发起离职");
        long running = offboardingMapper.selectCount(new LambdaQueryWrapper<OffOffboarding>()
                .eq(OffOffboarding::getEmpId, off.getEmpId())
                .in(OffOffboarding::getDocStatus, "草稿", "待审批", "待离职", "待确认"));
        if (running > 0) throw new BizException("该员工存在进行中的离职单");
        off.setOffNo(nextNo("OB"));
        off.setEmpName(emp.getEmpName());
        off.setPositionName(emp.getPositionName());
        OrgDepartment dept = emp.getDeptId() == null ? null : departmentMapper.selectById(emp.getDeptId());
        off.setDeptName(dept == null ? null : dept.getDeptName());
        off.setDocStatus("草稿");
        off.setHandoverStatus("待交接");
        off.setCurrentStep(0);
        offboardingMapper.insert(off);
        return off;
    }

    @Transactional
    public void submitOffboarding(Long id) {
        OffOffboarding off = mustGetOff(id);
        if (!"草稿".equals(off.getDocStatus())) throw new BizException("仅草稿可提交");
        off.setDocStatus("待审批");
        off.setCurrentStep(1);
        offboardingMapper.updateById(off);
        systemService.recordApproval("离职", id, 1, "直接上级", currentUser(), "提交", null);
    }

    /** 多级审批：经理级/协商/单方加签中心负责人；终审通过生成默认交接清单 */
    @Transactional
    public void approveOffboarding(Long id, boolean pass, String opinion) {
        OffOffboarding off = mustGetOff(id);
        if (!"待审批".equals(off.getDocStatus())) throw new BizException("当前状态不可审批");
        boolean needLeader = inferNeedLeader("离职", id);
        List<String> steps = chainOf("离职", needLeader);
        int step = off.getCurrentStep() == null ? 1 : off.getCurrentStep();
        systemService.recordApproval("离职", id, step, steps.get(step - 1), currentUser(), pass ? "通过" : "驳回", opinion);
        if (!pass) {
            off.setDocStatus("已撤销");
        } else if (step < steps.size()) {
            off.setCurrentStep(step + 1);
        } else {
            off.setDocStatus("待离职");
            createDefaultHandoverItems(off.getId());
        }
        offboardingMapper.updateById(off);
    }

    /** 默认交接清单：工作交接/资产归还/账号停用为必备 */
    private void createDefaultHandoverItems(Long offId) {
        String[][] items = {
                {"工作交接", "工作内容与待办交接", "1"},
                {"资产归还", "办公设备与资产归还", "1"},
                {"账号停用", "系统账号与权限停用", "1"},
                {"财务结算", "报销与借款清算", "0"},
                {"合同文件", "纸质合同与档案移交", "0"}
        };
        for (String[] it : items) {
            OffHandoverItem item = new OffHandoverItem();
            item.setOffId(offId);
            item.setItemType(it[0]);
            item.setItemName(it[1]);
            item.setIsRequired(Integer.parseInt(it[2]));
            item.setStatus("待处理");
            handoverItemMapper.insert(item);
        }
    }

    public List<OffHandoverItem> handoverItems(Long offId) {
        return handoverItemMapper.selectList(new LambdaQueryWrapper<OffHandoverItem>()
                .eq(OffHandoverItem::getOffId, offId).orderByAsc(OffHandoverItem::getId));
    }

    /** 更新交接项：不适用须填原因；全部完成则单据交接状态=已完成 */
    @Transactional
    public void updateHandoverItem(Long itemId, String status, String naReason) {
        OffHandoverItem item = handoverItemMapper.selectById(itemId);
        if (item == null) throw new BizException("交接项不存在");
        if ("不适用".equals(status) && (naReason == null || naReason.isBlank())) {
            throw new BizException("选不适用必须填写原因");
        }
        item.setStatus(status);
        item.setNaReason(naReason);
        handoverItemMapper.updateById(item);
        List<OffHandoverItem> all = handoverItems(item.getOffId());
        OffOffboarding off = mustGetOff(item.getOffId());
        boolean allDone = all.stream().allMatch(i -> "已完成".equals(i.getStatus()) || "不适用".equals(i.getStatus()));
        off.setHandoverStatus(allDone ? "已完成" : "交接中");
        if ("待离职".equals(off.getDocStatus()) && off.getLastWorkDate().isBefore(LocalDate.now().plusDays(1))) {
            off.setDocStatus("待确认");
        }
        offboardingMapper.updateById(off);
    }

    /** 确认离职四前置：审批通过 + 最后工作日≤今天 + 必备交接完成 + 无进行中异动 */
    @Transactional
    public void confirmOffboarding(Long id) {
        OffOffboarding off = mustGetOff(id);
        if (!"待离职".equals(off.getDocStatus()) && !"待确认".equals(off.getDocStatus())) {
            throw new BizException("当前状态不可确认离职");
        }
        if (off.getLastWorkDate().isAfter(LocalDate.now())) throw new BizException("最后工作日未到");
        List<OffHandoverItem> items = handoverItems(id);
        List<String> undone = items.stream()
                .filter(i -> i.getIsRequired() != null && i.getIsRequired() == 1)
                .filter(i -> !"已完成".equals(i.getStatus()) && !"不适用".equals(i.getStatus()))
                .map(OffHandoverItem::getItemName).toList();
        if (!undone.isEmpty()) throw new BizException("必备交接未完成：" + String.join("、", undone));
        long mvRunning = movementMapper.selectCount(new LambdaQueryWrapper<MvMovement>()
                .eq(MvMovement::getEmpId, off.getEmpId())
                .in(MvMovement::getDocStatus, "草稿", "待审批", "待生效"));
        if (mvRunning > 0) throw new BizException("存在进行中的异动单");

        EmpEmployee emp = employeeMapper.selectById(off.getEmpId());
        emp.setEmpStatus("离职");
        employeeMapper.updateById(emp);
        EmpJobRecord current = jobRecordMapper.selectOne(new LambdaQueryWrapper<EmpJobRecord>()
                .eq(EmpJobRecord::getEmpId, off.getEmpId()).eq(EmpJobRecord::getIsCurrent, 1));
        if (current != null) {
            current.setIsCurrent(0);
            current.setEndDate(off.getLastWorkDate());
            jobRecordMapper.updateById(current);
        }
        List<CtrContract> active = contractMapper.selectList(new LambdaQueryWrapper<CtrContract>()
                .eq(CtrContract::getEmpId, off.getEmpId()).eq(CtrContract::getStatus, "生效中"));
        for (CtrContract c : active) {
            c.setStatus("已解除");
            c.setReleaseDate(off.getLastWorkDate());
            c.setReleaseReason("离职解除：" + off.getOffType());
            contractMapper.updateById(c);
            growthService.emit(off.getEmpId(), emp.getEmpNo(), off.getEmpName(), "合同解除", off.getLastWorkDate(),
                    off.getEmpName() + "合同解除", c.getContractNo() + " 因离职解除", "合同管理", c.getContractNo(), 1);
        }
        off.setContractStatus(active.isEmpty() ? "无生效合同" : "已解除");
        growthService.emit(off.getEmpId(), emp.getEmpNo(), off.getEmpName(), "离职", off.getLastWorkDate(),
                off.getEmpName() + "离职", off.getOffType() + "：" + (off.getOffReason() == null ? "" : off.getOffReason()),
                "离职管理", off.getOffNo(), 1);
        off.setPerfStatus("已处理");
        off.setDocStatus("已离职");
        offboardingMapper.updateById(off);
    }

    @Transactional
    public void updateHandover(Long id, String handoverStatus) {
        OffOffboarding off = mustGetOff(id);
        off.setHandoverStatus(handoverStatus);
        if ("待离职".equals(off.getDocStatus()) && off.getLastWorkDate().isBefore(LocalDate.now().plusDays(1))) {
            off.setDocStatus("待确认");
        }
        offboardingMapper.updateById(off);
    }

    // ==================== 合同 ====================
    public PageResult<CtrContract> contractPage(String status, String keyword, long pageNum, long pageSize) {
        LambdaQueryWrapper<CtrContract> qw = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) qw.eq(CtrContract::getStatus, status);
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(CtrContract::getEmpName, keyword).or().like(CtrContract::getContractNo, keyword));
        }
        qw.orderByAsc(CtrContract::getEndDate);
        return PageResult.of(contractMapper.selectPage(new Page<>(pageNum, pageSize), qw));
    }

    @Transactional
    public void signContract(Long id) {
        CtrContract c = mustGetContract(id);
        if (!"待签订".equals(c.getStatus())) throw new BizException("当前状态不可签订");
        c.setSignDate(LocalDate.now());
        c.setStatus(c.getStartDate().isAfter(LocalDate.now()) ? "待生效" : "生效中");
        contractMapper.updateById(c);
        EmpEmployee emp = employeeMapper.selectById(c.getEmpId());
        growthService.emit(c.getEmpId(), emp == null ? null : emp.getEmpNo(), c.getEmpName(), "合同签订", LocalDate.now(),
                c.getEmpName() + "合同签订", c.getContractNo() + " " + c.getContractType(), "合同管理", c.getContractNo(), 1);
    }

    @Transactional
    public CtrContract renewContract(Long id, LocalDate newEndDate) {
        CtrContract old = mustGetContract(id);
        if (!"生效中".equals(old.getStatus())) throw new BizException("仅生效中合同可续签");
        old.setStatus("已续签");
        contractMapper.updateById(old);
        CtrContract neo = new CtrContract();
        neo.setContractNo(old.getContractNo().replaceAll("-\\d+$", "") + "-" + String.format("%02d",
                contractMapper.selectCount(new LambdaQueryWrapper<CtrContract>().eq(CtrContract::getEmpId, old.getEmpId())).intValue() + 1));
        neo.setEmpId(old.getEmpId());
        neo.setEmpName(old.getEmpName());
        neo.setContractType(old.getContractType());
        neo.setSignDate(LocalDate.now());
        neo.setStartDate(old.getEndDate() == null ? LocalDate.now() : old.getEndDate().plusDays(1));
        neo.setEndDate(newEndDate);
        neo.setStatus("生效中");
        neo.setSourceType("续签生成");
        neo.setOriginNo(old.getContractNo());
        contractMapper.insert(neo);
        EmpEmployee emp = employeeMapper.selectById(old.getEmpId());
        growthService.emit(old.getEmpId(), emp == null ? null : emp.getEmpNo(), old.getEmpName(), "合同续签", LocalDate.now(),
                old.getEmpName() + "合同续签", old.getContractNo() + " → " + neo.getContractNo(), "合同管理", neo.getContractNo(), 1);
        return neo;
    }

    @Transactional
    public void releaseContract(Long id, String reason) {
        CtrContract c = mustGetContract(id);
        if (!"生效中".equals(c.getStatus())) throw new BizException("仅生效中合同可解除");
        c.setStatus("已解除");
        c.setReleaseDate(LocalDate.now());
        c.setReleaseReason(reason);
        contractMapper.updateById(c);
        growthService.emit(c.getEmpId(), null, c.getEmpName(), "合同解除", LocalDate.now(),
                c.getEmpName() + "合同解除", c.getContractNo() + "：" + reason, "合同管理", c.getContractNo(), 1);
    }

    @Transactional
    public int expireDueContracts() {
        List<CtrContract> due = contractMapper.selectList(new LambdaQueryWrapper<CtrContract>()
                .eq(CtrContract::getStatus, "生效中")
                .isNotNull(CtrContract::getEndDate)
                .lt(CtrContract::getEndDate, LocalDate.now()));
        for (CtrContract c : due) {
            c.setStatus("已到期");
            contractMapper.updateById(c);
        }
        return due.size();
    }

    // ==================== 工具 ====================
    private ObOnboarding mustGetOnboarding(Long id) {
        ObOnboarding o = onboardingMapper.selectById(id);
        if (o == null) throw new BizException("入职单不存在");
        return o;
    }

    private RegRegularization mustGetReg(Long id) {
        RegRegularization r = regMapper.selectById(id);
        if (r == null) throw new BizException("转正单不存在");
        return r;
    }

    private MvMovement mustGetMovement(Long id) {
        MvMovement m = movementMapper.selectById(id);
        if (m == null) throw new BizException("异动单不存在");
        return m;
    }

    private OffOffboarding mustGetOff(Long id) {
        OffOffboarding o = offboardingMapper.selectById(id);
        if (o == null) throw new BizException("离职单不存在");
        return o;
    }

    private CtrContract mustGetContract(Long id) {
        CtrContract c = contractMapper.selectById(id);
        if (c == null) throw new BizException("合同不存在");
        return c;
    }

    private String currentUser() {
        var u = UserContext.get();
        return u == null ? "system" : u.getRealName();
    }

    private String judgeMvType(String fromLevel, String toLevel) {
        if (fromLevel == null || toLevel == null || fromLevel.equals(toLevel)) return "调岗";
        int from = levelRank(fromLevel), to = levelRank(toLevel);
        return to > from ? "晋升" : (to < from ? "降职" : "调岗");
    }

    private int levelRank(String code) {
        try {
            return Integer.parseInt(code.replaceAll("\\D", ""));
        } catch (Exception e) {
            return 0;
        }
    }

    private String nextNo(String prefix) {
        return prefix + "-" + LocalDate.now().getYear() + "-" + String.format("%04d", System.currentTimeMillis() % 10000);
    }

    private String nextEmpNo() {
        long count = employeeMapper.selectCount(null);
        return String.format("E%04d", count + 1);
    }
}
