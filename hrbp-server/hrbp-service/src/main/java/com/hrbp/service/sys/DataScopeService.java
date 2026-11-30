package com.hrbp.service.sys;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hrbp.common.security.LoginUser;
import com.hrbp.common.security.UserContext;
import com.hrbp.domain.employee.entity.EmpEmployee;
import com.hrbp.domain.employee.mapper.EmpEmployeeMapper;
import com.hrbp.domain.org.entity.OrgDepartment;
import com.hrbp.domain.org.mapper.OrgDepartmentMapper;
import com.hrbp.domain.system.entity.SysUser;
import com.hrbp.domain.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

/** 数据范围：本人/本团队(直接上级)/本部门/本中心(含下级)/全量 */
@Service
@RequiredArgsConstructor
public class DataScopeService {
    private final SysUserMapper userMapper;
    private final OrgDepartmentMapper departmentMapper;
    private final EmpEmployeeMapper employeeMapper;

    public record Scope(List<Long> deptIds, List<Long> empIds, boolean all) {}

    public Scope currentScope() {
        LoginUser lu = UserContext.get();
        if (lu == null || lu.isAdmin()) {
            return new Scope(null, null, true);
        }
        SysUser user = userMapper.selectById(lu.getUserId());
        if (user == null) return new Scope(null, null, true);
        // 直接上级角色：仅本团队（直属下级员工）
        if (hasRole(lu, "DIRECT_MANAGER") && user.getEmpId() != null) {
            List<Long> empIds = employeeMapper.selectList(new LambdaQueryWrapper<EmpEmployee>()
                            .eq(EmpEmployee::getDirectLeaderId, user.getEmpId()))
                    .stream().map(EmpEmployee::getId).toList();
            return new Scope(null, empIds, false);
        }
        // HRBP/中心负责人/部门负责人：本中心含下级部门
        if (user.getDeptId() != null) {
            List<Long> deptIds = descendantDeptIds(user.getDeptId());
            return new Scope(deptIds, null, false);
        }
        return new Scope(null, null, true);
    }

    private boolean hasRole(LoginUser lu, String roleCode) {
        return lu.getRoleCodes() != null && lu.getRoleCodes().contains(roleCode);
    }

    /** 本中心及全部下级部门 id */
    public List<Long> descendantDeptIds(Long rootDeptId) {
        List<OrgDepartment> all = departmentMapper.selectList(null);
        java.util.Map<Long, List<OrgDepartment>> byParent = new java.util.HashMap<>();
        for (OrgDepartment d : all) {
            byParent.computeIfAbsent(d.getParentId() == null ? 0L : d.getParentId(), k -> new java.util.ArrayList<>()).add(d);
        }
        java.util.List<Long> ids = new java.util.ArrayList<>();
        java.util.Deque<Long> queue = new java.util.ArrayDeque<>();
        queue.add(rootDeptId);
        while (!queue.isEmpty()) {
            Long cur = queue.poll();
            ids.add(cur);
            for (OrgDepartment child : byParent.getOrDefault(cur, List.of())) {
                queue.add(child.getId());
            }
        }
        return ids;
    }

    public List<Long> allowedEmpIdsOfUser() {
        Scope scope = currentScope();
        if (scope.all()) return null;
        if (scope.empIds() != null) return scope.empIds();
        if (scope.deptIds() != null) {
            return employeeMapper.selectList(new LambdaQueryWrapper<EmpEmployee>()
                            .in(EmpEmployee::getDeptId, scope.deptIds()))
                    .stream().map(EmpEmployee::getId).toList();
        }
        return List.of();
    }
}
