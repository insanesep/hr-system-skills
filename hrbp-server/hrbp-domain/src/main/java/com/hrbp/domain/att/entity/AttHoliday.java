package com.hrbp.domain.att.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.hrbp.domain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("att_holiday")
public class AttHoliday extends BaseEntity {
    private LocalDate holidayDate;
    private String holidayName;
    private String holidayType;
}
