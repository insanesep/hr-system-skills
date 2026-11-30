package com.hrbp.domain.sys.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_attachment")
public class SysAttachment {
    @TableId(type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String bizType;
    private Long bizId;
    private String fileName;
    private String fileType;
    private String fileExt;
    private Long fileSize;
    private String storagePath;
    private String uploader;
    private LocalDateTime createTime;
    private Integer deleted;
}
