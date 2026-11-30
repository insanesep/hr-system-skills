package com.hrbp.service.sys;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hrbp.common.core.BizException;
import com.hrbp.common.core.PageResult;
import com.hrbp.domain.sys.entity.ApprovalRecord;
import com.hrbp.domain.sys.mapper.ApprovalRecordMapper;
import com.hrbp.domain.system.entity.SysMenu;
import com.hrbp.domain.system.entity.SysRole;
import com.hrbp.domain.system.entity.SysRoleMenu;
import com.hrbp.domain.system.entity.SysUser;
import com.hrbp.domain.system.entity.SysUserRole;
import com.hrbp.domain.system.mapper.SysMenuMapper;
import com.hrbp.domain.system.mapper.SysRoleMapper;
import com.hrbp.domain.system.mapper.SysRoleMenuMapper;
import com.hrbp.domain.system.mapper.SysUserMapper;
import com.hrbp.domain.system.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SystemService {
    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysMenuMapper menuMapper;
    private final ApprovalRecordMapper approvalMapper;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    // ========== 用户管理 ==========
    public PageResult<SysUser> userPage(String keyword, long pageNum, long pageSize) {
        LambdaQueryWrapper<SysUser> qw = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(SysUser::getUsername, keyword).or().like(SysUser::getRealName, keyword));
        }
        Page<SysUser> page = userMapper.selectPage(new Page<>(pageNum, pageSize), qw);
        page.getRecords().forEach(u -> u.setPassword(null));
        return PageResult.of(page);
    }

    @Transactional
    public SysUser saveUser(SysUser user) {
        if (user.getId() == null) {
            if (user.getPassword() == null || user.getPassword().isBlank()) {
                user.setPassword("admin123");
            }
            user.setPassword(encoder.encode(user.getPassword()));
            user.setStatus(1);
            userMapper.insert(user);
        } else {
            user.setPassword(null);
            userMapper.updateById(user);
        }
        return user;
    }

    @Transactional
    public void toggleUserStatus(Long id, Integer status) {
        SysUser u = userMapper.selectById(id);
        if (u == null) throw new BizException("用户不存在");
        if ("admin".equals(u.getUsername())) throw new BizException("内置管理员不可停用");
        u.setStatus(status);
        userMapper.updateById(u);
    }

    public List<Long> userRoleIds(Long userId) {
        return userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId))
                .stream().map(SysUserRole::getRoleId).toList();
    }

    @Transactional
    public void assignRoles(Long userId, List<Long> roleIds) {
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        for (Long roleId : roleIds) {
            SysUserRole ur = new SysUserRole();
            ur.setUserId(userId);
            ur.setRoleId(roleId);
            userRoleMapper.insert(ur);
        }
    }

    // ========== 角色管理 ==========
    public List<SysRole> listRoles() {
        return roleMapper.selectList(new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId));
    }

    @Transactional
    public SysRole saveRole(SysRole role) {
        if (role.getId() == null) roleMapper.insert(role);
        else roleMapper.updateById(role);
        return role;
    }

    public List<Long> roleMenuIds(Long roleId) {
        return roleMenuMapper.selectList(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, roleId))
                .stream().map(SysRoleMenu::getMenuId).toList();
    }

    @Transactional
    public void grantMenus(Long roleId, List<Long> menuIds) {
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, roleId));
        for (Long menuId : menuIds) {
            SysRoleMenu rm = new SysRoleMenu();
            rm.setRoleId(roleId);
            rm.setMenuId(menuId);
            roleMenuMapper.insert(rm);
        }
    }

    public List<SysMenu> menuTree() {
        return menuMapper.selectList(new LambdaQueryWrapper<SysMenu>().orderByAsc(SysMenu::getSort));
    }

    // ========== 审批记录 ==========
    public void recordApproval(String bizType, Long bizId, int stepNo, String stepName, String approver, String action, String opinion) {
        ApprovalRecord r = new ApprovalRecord();
        r.setBizType(bizType);
        r.setBizId(bizId);
        r.setStepNo(stepNo);
        r.setStepName(stepName);
        r.setApprover(approver);
        r.setAction(action);
        r.setOpinion(opinion);
        r.setCreateTime(java.time.LocalDateTime.now());
        approvalMapper.insert(r);
    }

    public List<ApprovalRecord> listApprovals(String bizType, Long bizId) {
        return approvalMapper.selectList(new LambdaQueryWrapper<ApprovalRecord>()
                .eq(ApprovalRecord::getBizType, bizType).eq(ApprovalRecord::getBizId, bizId)
                .orderByAsc(ApprovalRecord::getCreateTime));
    }
}
