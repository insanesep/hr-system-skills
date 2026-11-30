package com.hrbp.web.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hrbp.common.core.PageResult;
import com.hrbp.common.core.Result;
import com.hrbp.domain.recruit.entity.RecruitChannelConfig;
import com.hrbp.domain.recruit.entity.RecruitEffConfig;
import com.hrbp.domain.recruit.entity.RecruitSalaryBand;
import com.hrbp.domain.recruit.mapper.RecruitChannelConfigMapper;
import com.hrbp.domain.recruit.mapper.RecruitEffConfigMapper;
import com.hrbp.domain.recruit.mapper.RecruitSalaryBandMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recruit/dashboard-config")
@RequiredArgsConstructor
public class RecruitDashboardConfigController {
    private final RecruitChannelConfigMapper channelMapper;
    private final RecruitSalaryBandMapper bandMapper;
    private final RecruitEffConfigMapper effMapper;

    @GetMapping("/channels")
    public Result<List<RecruitChannelConfig>> channels() {
        return Result.ok(channelMapper.selectList(new LambdaQueryWrapper<RecruitChannelConfig>().orderByAsc(RecruitChannelConfig::getId)));
    }

    @PostMapping("/channels")
    public Result<RecruitChannelConfig> saveChannel(@RequestBody RecruitChannelConfig c) {
        if (c.getId() == null) channelMapper.insert(c); else channelMapper.updateById(c);
        return Result.ok(c);
    }

    @GetMapping("/salary-bands")
    public Result<List<RecruitSalaryBand>> bands() {
        return Result.ok(bandMapper.selectList(new LambdaQueryWrapper<RecruitSalaryBand>().orderByAsc(RecruitSalaryBand::getBandMin)));
    }

    @PostMapping("/salary-bands")
    public Result<RecruitSalaryBand> saveBand(@RequestBody RecruitSalaryBand b) {
        if (b.getId() == null) bandMapper.insert(b); else bandMapper.updateById(b);
        return Result.ok(b);
    }

    @GetMapping("/eff-configs")
    public Result<List<RecruitEffConfig>> effs(@RequestParam(required = false) String quarter) {
        LambdaQueryWrapper<RecruitEffConfig> qw = new LambdaQueryWrapper<>();
        if (quarter != null && !quarter.isBlank()) qw.eq(RecruitEffConfig::getQuarter, quarter);
        return Result.ok(effMapper.selectList(qw.orderByAsc(RecruitEffConfig::getHrName)));
    }

    @PostMapping("/eff-configs")
    public Result<RecruitEffConfig> saveEff(@RequestBody RecruitEffConfig e) {
        if (e.getId() == null) effMapper.insert(e); else effMapper.updateById(e);
        return Result.ok(e);
    }
}
