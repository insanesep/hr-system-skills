package com.hrbp.service.employee;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hrbp.common.core.BizException;
import com.hrbp.common.core.PageResult;
import com.hrbp.domain.employee.entity.EmpAttachment;
import com.hrbp.domain.employee.entity.EmpContract;
import com.hrbp.domain.employee.entity.EmpEmployee;
import com.hrbp.domain.employee.entity.EmpJobRecord;
import com.hrbp.domain.employee.entity.EmpPerfRecord;
import com.hrbp.domain.employee.mapper.EmpAttachmentMapper;
import com.hrbp.domain.employee.mapper.EmpContractMapper;
import com.hrbp.domain.flow.entity.CtrContract;
import com.hrbp.domain.flow.mapper.CtrContractMapper;
import com.hrbp.domain.employee.mapper.EmpEmployeeMapper;
import com.hrbp.domain.employee.mapper.EmpJobRecordMapper;
import com.hrbp.domain.employee.mapper.EmpPerfRecordMapper;
import com.hrbp.domain.org.entity.OrgDepartment;
import com.hrbp.domain.org.mapper.OrgDepartmentMapper;
import com.hrbp.service.sys.DataScopeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class EmployeeService {
    private final EmpEmployeeMapper employeeMapper;
    private final EmpJobRecordMapper jobRecordMapper;
    private final EmpPerfRecordMapper perfRecordMapper;
    private final EmpContractMapper empContractMapper;
    private final CtrContractMapper contractMapper;
    private final EmpAttachmentMapper attachmentMapper;
    private final OrgDepartmentMapper departmentMapper;
    private final DataScopeService dataScopeService;

    /** 员工列表：关键字 + 部门/在职状态/入职日期区间，入职日期倒序 + 工号升序 */
    public PageResult<EmpEmployee> page(String keyword, Long deptId, String empStatus,
                                        String hireDateStart, String hireDateEnd,
                                        long pageNum, long pageSize) {
        LambdaQueryWrapper<EmpEmployee> qw = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(EmpEmployee::getEmpName, keyword)
                    .or().like(EmpEmployee::getEmpNo, keyword)
                    .or().like(EmpEmployee::getPhone, keyword));
        }
        if (deptId != null) qw.eq(EmpEmployee::getDeptId, deptId);
        if (empStatus != null && !empStatus.isBlank()) qw.eq(EmpEmployee::getEmpStatus, empStatus);
        if (hireDateStart != null && !hireDateStart.isBlank()) qw.ge(EmpEmployee::getHireDate, hireDateStart);
        if (hireDateEnd != null && !hireDateEnd.isBlank()) qw.le(EmpEmployee::getHireDate, hireDateEnd);
        // 数据范围过滤
        var scope = dataScopeService.currentScope();
        if (!scope.all()) {
            if (scope.empIds() != null) {
                qw.in(EmpEmployee::getId, scope.empIds().isEmpty() ? List.of(-1L) : scope.empIds());
            } else if (scope.deptIds() != null) {
                qw.in(EmpEmployee::getDeptId, scope.deptIds());
            }
        }
        qw.orderByDesc(EmpEmployee::getHireDate).orderByAsc(EmpEmployee::getEmpNo);
        Page<EmpEmployee> page = employeeMapper.selectPage(new Page<>(pageNum, pageSize), qw);
        page.getRecords().forEach(this::fillNames);
        return PageResult.of(page);
    }

    /** 员工明细：基本信息 + 任职记录 + 绩效 + 合同 + 附件 */
    public Map<String, Object> detail(Long id) {
        EmpEmployee emp = employeeMapper.selectById(id);
        if (emp == null) throw new BizException("员工不存在");
        Map<String, Object> result = new HashMap<>();
        fillNames(emp);
        result.put("info", emp);
        result.put("jobRecords", jobRecordMapper.selectList(
                new LambdaQueryWrapper<EmpJobRecord>().eq(EmpJobRecord::getEmpId, id).orderByDesc(EmpJobRecord::getStartDate)));
        result.put("perfRecords", perfRecordMapper.selectList(
                new LambdaQueryWrapper<EmpPerfRecord>().eq(EmpPerfRecord::getEmpId, id).orderByDesc(EmpPerfRecord::getEvalDate)));
        result.put("contracts", contractMapper.selectList(
                new LambdaQueryWrapper<CtrContract>().eq(CtrContract::getEmpId, id).orderByDesc(CtrContract::getStartDate)));
        result.put("attachments", attachmentMapper.selectList(
                new LambdaQueryWrapper<EmpAttachment>().eq(EmpAttachment::getEmpId, id).orderByDesc(EmpAttachment::getUploadDate)));
        return result;
    }

    private void fillNames(EmpEmployee emp) {
        if (emp.getDeptId() != null) {
            OrgDepartment dept = departmentMapper.selectById(emp.getDeptId());
            emp.setDeptName(dept == null ? null : dept.getDeptName());
        }
        if (emp.getDirectLeaderId() != null) {
            EmpEmployee leader = employeeMapper.selectById(emp.getDirectLeaderId());
            emp.setDirectLeaderName(leader == null ? null : leader.getEmpName());
        }
    }

    public List<EmpEmployee> listAll() {
        return employeeMapper.selectList(new LambdaQueryWrapper<EmpEmployee>()
                .eq(EmpEmployee::getEmpStatus, "在职").orderByAsc(EmpEmployee::getEmpNo));
    }
}
