package com.hrbp.web.controller;

import com.hrbp.common.core.Result;
import com.hrbp.service.exporter.ExportService;
import com.hrbp.service.importer.ImportService;
import com.hrbp.service.org.PosMappingService;
import com.hrbp.common.core.PageResult;
import com.hrbp.domain.org.entity.PosMapping;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api/ie")
@RequiredArgsConstructor
public class ImportExportController {
    private final ImportService importService;
    private final ExportService exportService;
    private final PosMappingService mappingService;

    // ===== 导入 =====
    @PostMapping("/import/est")
    public Result<Map<String, Object>> importEst(@RequestParam MultipartFile file) {
        return Result.ok(importService.importEst(file));
    }

    @PostMapping("/import/demand")
    public Result<Map<String, Object>> importDemand(@RequestParam MultipartFile file) {
        return Result.ok(importService.importDemand(file));
    }

    @PostMapping("/import/punch")
    public Result<Map<String, Object>> importPunch(@RequestParam MultipartFile file) {
        return Result.ok(importService.importPunch(file));
    }

    // ===== 导出 =====
    @GetMapping("/export/employees")
    public ResponseEntity<String> exportEmployees() {
        return csv("employees.csv", exportService.employees());
    }

    @GetMapping("/export/est")
    public ResponseEntity<String> exportEst() {
        return csv("establishment.csv", exportService.establishment());
    }

    @GetMapping("/export/demands")
    public ResponseEntity<String> exportDemands() {
        return csv("demands.csv", exportService.demands());
    }

    @GetMapping("/export/contracts")
    public ResponseEntity<String> exportContracts() {
        return csv("contracts.csv", exportService.contracts());
    }

    @GetMapping("/export/att-month")
    public ResponseEntity<String> exportAttMonth(@RequestParam(required = false) String month) {
        return csv("attendance-month.csv", exportService.attendanceMonth(month));
    }

    private ResponseEntity<String> csv(String filename, String content) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + filename)
                .body(content);
    }

    // ===== 岗位映射 =====
    @PostMapping("/mapping/refresh")
    public Result<Map<String, Object>> refresh() {
        return Result.ok(mappingService.refresh());
    }

    @GetMapping("/mapping/page")
    public Result<PageResult<PosMapping>> mappingPage(@RequestParam(required = false) String matchResult,
                                                      @RequestParam(required = false) String switchStatus,
                                                      @RequestParam(required = false) String keyword,
                                                      @RequestParam(defaultValue = "1") long pageNum,
                                                      @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(mappingService.page(matchResult, switchStatus, keyword, pageNum, pageSize));
    }

    @GetMapping("/mapping/stats")
    public Result<Map<String, Object>> mappingStats() {
        return Result.ok(mappingService.stats());
    }

    @PostMapping("/mapping/{id}/switch")
    public Result<Void> switchPosition(@PathVariable Long id) {
        mappingService.switchPosition(id);
        return Result.ok();
    }

    @PostMapping("/mapping/{id}/ignore")
    public Result<Void> ignoreMapping(@PathVariable Long id) {
        mappingService.ignore(id);
        return Result.ok();
    }
}
