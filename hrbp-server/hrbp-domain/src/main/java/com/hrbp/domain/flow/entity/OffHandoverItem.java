package com.hrbp.domain.flow.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.hrbp.domain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("off_handover_item")
public class OffHandoverItem extends BaseEntity {
    private Long offId;
    private String itemType;
    private String itemName;
    private Integer isRequired;
    private String status;
    private String naReason;
}
