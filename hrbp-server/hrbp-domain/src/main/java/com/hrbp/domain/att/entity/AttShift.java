package com.hrbp.domain.att.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.hrbp.domain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("att_shift")
public class AttShift extends BaseEntity {
    private String shiftName;
    private java.time.LocalTime workStart;
    private java.time.LocalTime workEnd;
    private Integer checkTimes;
    private Integer flexibleMinutes;
    private Integer crossDay;
    private Integer status;
}
