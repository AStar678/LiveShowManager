package com.bjtu.homework.controller;

import com.bjtu.homework.aspect.ApiCache;
import com.bjtu.homework.entity.ShowerStats;
import com.bjtu.homework.service.RewardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/rank")
@CrossOrigin(origins = "*")
public class RewardController {

    @Autowired
    private RewardService rewardService;

    @GetMapping("/top50")
    @ApiCache(duration = 60000)
    public List<ShowerStats> getTop50() {
        return rewardService.getTop50Streamers();
    }
}
