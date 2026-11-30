package com.hrbp.domain.perf.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.hrbp.domain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("perf_roster")
public class PerfRoster extends BaseEntity {
    private Long periodId;
    private Long empId;
    private String empName;
    private String deptName;
    private Integer included;
}
