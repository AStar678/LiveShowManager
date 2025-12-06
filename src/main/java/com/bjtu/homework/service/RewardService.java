package com.bjtu.homework.service;

import com.bjtu.homework.entity.ShowerStats;
import java.util.List;


public interface RewardService {

    List<ShowerStats> getTop50Streamers();
}
