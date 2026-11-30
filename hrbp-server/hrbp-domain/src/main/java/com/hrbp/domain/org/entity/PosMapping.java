package com.hrbp.domain.org.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.hrbp.domain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pos_mapping")
public class PosMapping extends BaseEntity {
    private Long empId;
    private String empNo;
    private String empName;
    private String currentPosition;
    private String jobLevel;
    private Long stdPositionId;
    private String stdPositionName;
    private String matchResult;
    private String switchStatus;
}
