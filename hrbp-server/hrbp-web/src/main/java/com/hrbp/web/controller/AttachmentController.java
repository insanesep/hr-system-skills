package com.hrbp.web.controller;

import com.hrbp.common.core.Result;
import com.hrbp.domain.sys.entity.SysAttachment;
import com.hrbp.service.sys.AttachmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/attachment")
@RequiredArgsConstructor
public class AttachmentController {
    private final AttachmentService attachmentService;

    @PostMapping("/upload")
    public Result<SysAttachment> upload(@RequestParam String bizType,
                                        @RequestParam Long bizId,
                                        @RequestParam(required = false) String fileType,
                                        @RequestParam MultipartFile file) {
        return Result.ok(attachmentService.upload(bizType, bizId, fileType, file));
    }

    @GetMapping("/list")
    public Result<List<SysAttachment>> list(@RequestParam String bizType, @RequestParam Long bizId) {
        return Result.ok(attachmentService.list(bizType, bizId));
    }

    /** 在线预览（不提供下载外链） */
    @GetMapping("/preview/{id}")
    public ResponseEntity<Resource> preview(@PathVariable Long id) {
        SysAttachment meta = attachmentService.meta(id);
        Resource resource = attachmentService.load(id);
        String contentType = switch (meta.getFileExt() == null ? "" : meta.getFileExt()) {
            case "pdf" -> "application/pdf";
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            default -> "application/octet-stream";
        };
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename*=UTF-8''" + URLEncoder.encode(meta.getFileName(), StandardCharsets.UTF_8))
                .body(resource);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        attachmentService.delete(id);
        return Result.ok();
    }
}
