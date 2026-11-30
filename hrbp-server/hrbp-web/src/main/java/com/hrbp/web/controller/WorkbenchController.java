package com.hrbp.web.controller;

import com.hrbp.common.core.Result;
import com.hrbp.service.workbench.WorkbenchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/workbench")
@RequiredArgsConstructor
public class WorkbenchController {
    private final WorkbenchService workbenchService;

    @GetMapping
    public Result<Map<String, Object>> all(@RequestParam(required = false) Long centerId) {
        Map<String, Object> m = new HashMap<>();
        m.put("todos", workbenchService.todos());
        m.put("alerts", workbenchService.alerts());
        m.put("overview", workbenchService.overview(centerId));
        m.put("schedule", workbenchService.schedule());
        m.put("trend", workbenchService.trend());
        m.put("estUtil", workbenchService.estUtilization());
        return Result.ok(m);
    }

    @GetMapping("/export")
    public org.springframework.http.ResponseEntity<String> export(@RequestParam(required = false) Long centerId) {
        var overview = workbenchService.overview(centerId);
        var todos = workbenchService.todos();
        var alerts = workbenchService.alerts();
        StringBuilder sb = new StringBuilder("﻿");
        sb.append("数据卡,数值\n");
        overview.forEach((k, v) -> sb.append(k).append(',').append(v).append('\n'));
        sb.append("\n待办,数量\n");
        todos.forEach(t -> sb.append(t.get("label")).append(',').append(t.get("count")).append('\n'));
        sb.append("\n级别,类型,内容\n");
        alerts.forEach(a -> sb.append(a.get("level")).append(',').append(a.get("type")).append(',').append(a.get("content")).append('\n'));
        return org.springframework.http.ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''workbench.csv")
                .body(sb.toString());
    }
}
