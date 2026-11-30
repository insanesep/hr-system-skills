package com.hrbp.domain.recruit.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.hrbp.domain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("recruit_channel_config")
public class RecruitChannelConfig extends BaseEntity {
    private String channelName;
    private java.math.BigDecimal costPerCv;
    private Integer status;
}
