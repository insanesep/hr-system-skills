package com.hrbp.domain.att.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.hrbp.domain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("att_exception")
public class AttException extends BaseEntity {
    private Long empId;
    private String empName;
    private LocalDate attDate;
    private String exceptionType;
    private String status;
    private String handleNote;
}
