package com.hrbp.domain.recruit.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.hrbp.domain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("recruit_eff_config")
public class RecruitEffConfig extends BaseEntity {
    private String quarter;
    private String hrName;
    private java.math.BigDecimal fte;
    private java.math.BigDecimal funnelWeight;
    private java.math.BigDecimal diagnosisLow;
}
