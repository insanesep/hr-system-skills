package com.hrbp.web.controller;

import com.hrbp.common.core.PageResult;
import com.hrbp.common.core.Result;
import com.hrbp.domain.sys.entity.ApprovalRecord;
import com.hrbp.domain.system.entity.SysMenu;
import com.hrbp.domain.system.entity.SysRole;
import com.hrbp.domain.system.entity.SysUser;
import com.hrbp.service.sys.SystemService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/system")
@RequiredArgsConstructor
public class SystemController {
    private final SystemService systemService;

    @GetMapping("/users")
    public Result<PageResult<SysUser>> users(@RequestParam(required = false) String keyword,
                                             @RequestParam(defaultValue = "1") long pageNum,
                                             @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(systemService.userPage(keyword, pageNum, pageSize));
    }

    @PostMapping("/users")
    public Result<SysUser> saveUser(@RequestBody SysUser user) {
        return Result.ok(systemService.saveUser(user));
    }

    @PostMapping("/users/{id}/status/{status}")
    public Result<Void> userStatus(@PathVariable Long id, @PathVariable Integer status) {
        systemService.toggleUserStatus(id, status);
        return Result.ok();
    }

    @GetMapping("/users/{id}/roles")
    public Result<List<Long>> userRoles(@PathVariable Long id) {
        return Result.ok(systemService.userRoleIds(id));
    }

    @PostMapping("/users/{id}/roles")
    public Result<Void> assignRoles(@PathVariable Long id, @RequestBody Map<String, List<Long>> body) {
        systemService.assignRoles(id, body.get("roleIds"));
        return Result.ok();
    }

    @GetMapping("/roles")
    public Result<List<SysRole>> roles() {
        return Result.ok(systemService.listRoles());
    }

    @PostMapping("/roles")
    public Result<SysRole> saveRole(@RequestBody SysRole role) {
        return Result.ok(systemService.saveRole(role));
    }

    @GetMapping("/roles/{id}/menus")
    public Result<List<Long>> roleMenus(@PathVariable Long id) {
        return Result.ok(systemService.roleMenuIds(id));
    }

    @PostMapping("/roles/{id}/menus")
    public Result<Void> grantMenus(@PathVariable Long id, @RequestBody Map<String, List<Long>> body) {
        systemService.grantMenus(id, body.get("menuIds"));
        return Result.ok();
    }

    @GetMapping("/menus/tree")
    public Result<List<SysMenu>> menuTree() {
        return Result.ok(systemService.menuTree());
    }

    @GetMapping("/approvals")
    public Result<List<ApprovalRecord>> approvals(@RequestParam String bizType, @RequestParam Long bizId) {
        return Result.ok(systemService.listApprovals(bizType, bizId));
    }
}
