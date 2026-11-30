package com.hrbp.service.sys;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hrbp.common.core.BizException;
import com.hrbp.common.security.UserContext;
import com.hrbp.domain.sys.entity.SysAttachment;
import com.hrbp.domain.sys.mapper.SysAttachmentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AttachmentService {
    private final SysAttachmentMapper attachmentMapper;

    @Value("${hrbp.upload-dir:./uploads}")
    private String uploadDir;

    private static final List<String> ALLOW_EXT = List.of("pdf", "png", "jpg", "jpeg", "doc", "docx", "xls", "xlsx");
    private static final long MAX_SIZE = 20 * 1024 * 1024L;

    @Transactional
    public SysAttachment upload(String bizType, Long bizId, String fileType, MultipartFile file) {
        if (file.isEmpty()) throw new BizException("文件为空");
        if (file.getSize() > MAX_SIZE) throw new BizException("文件超过 20MB 限制");
        String original = file.getOriginalFilename() == null ? "unnamed" : file.getOriginalFilename();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!ALLOW_EXT.contains(ext)) throw new BizException("不支持的文件类型：" + ext);
        try {
            String stored = UUID.randomUUID() + "." + ext;
            Path dir = Paths.get(uploadDir, bizType).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Path target = dir.resolve(stored);
            file.transferTo(target);

            SysAttachment a = new SysAttachment();
            a.setBizType(bizType);
            a.setBizId(bizId);
            a.setFileName(original);
            a.setFileType(fileType == null ? "其他" : fileType);
            a.setFileExt(ext);
            a.setFileSize(file.getSize());
            a.setStoragePath(target.toString());
            a.setUploader(UserContext.get() == null ? "system" : UserContext.get().getRealName());
            a.setCreateTime(java.time.LocalDateTime.now());
            attachmentMapper.insert(a);
            return a;
        } catch (IOException e) {
            throw new BizException("文件保存失败：" + e.getMessage());
        }
    }

    public List<SysAttachment> list(String bizType, Long bizId) {
        return attachmentMapper.selectList(new LambdaQueryWrapper<SysAttachment>()
                .eq(SysAttachment::getBizType, bizType).eq(SysAttachment::getBizId, bizId)
                .orderByDesc(SysAttachment::getCreateTime));
    }

    public Resource load(Long id) {
        SysAttachment a = attachmentMapper.selectById(id);
        if (a == null) throw new BizException("附件不存在");
        Path p = Paths.get(a.getStoragePath());
        if (!Files.exists(p)) throw new BizException("文件已丢失");
        return new FileSystemResource(p);
    }

    public SysAttachment meta(Long id) {
        return attachmentMapper.selectById(id);
    }

    @Transactional
    public void delete(Long id) {
        SysAttachment a = attachmentMapper.selectById(id);
        if (a == null) throw new BizException("附件不存在");
        attachmentMapper.deleteById(id);
        try {
            Files.deleteIfExists(Paths.get(a.getStoragePath()));
        } catch (IOException ignore) {
        }
    }
}
