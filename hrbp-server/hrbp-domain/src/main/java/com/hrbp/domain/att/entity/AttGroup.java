package com.hrbp.domain.att.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.hrbp.domain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("att_group")
public class AttGroup extends BaseEntity {
    private String groupName;
    private String orgScope;
    private Long shiftId;
    private Integer lateTolerance;
    private Integer confirmDeadline;
    private Integer status;
}
