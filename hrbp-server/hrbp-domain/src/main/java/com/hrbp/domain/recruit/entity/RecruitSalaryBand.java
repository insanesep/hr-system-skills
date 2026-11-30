package com.hrbp.domain.recruit.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.hrbp.domain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("recruit_salary_band")
public class RecruitSalaryBand extends BaseEntity {
    private String jobLevel;
    private java.math.BigDecimal bandMin;
    private java.math.BigDecimal bandMax;
    private java.math.BigDecimal riseWarnPct;
}
