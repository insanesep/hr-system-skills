package com.hrbp.domain.flow.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.hrbp.domain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("reg_eval_item")
public class RegEvalItem extends BaseEntity {
    private Long regId;
    private String itemName;
    private Integer weight;
    private java.math.BigDecimal selfScore;
    private java.math.BigDecimal managerScore;
    private String proxyReason;
}
