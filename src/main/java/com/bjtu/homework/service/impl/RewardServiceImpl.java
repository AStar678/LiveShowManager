package com.bjtu.homework.service.impl;

import com.bjtu.homework.dao.RewardDao;
import com.bjtu.homework.entity.ShowerRewardRecord;
import com.bjtu.homework.entity.ShowerStats;
import com.bjtu.homework.service.RewardService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;


@Service
public class RewardServiceImpl implements RewardService {

    @Autowired
    private RewardDao rewardDao;

    @Autowired
    private TransactionTemplate transactionTemplate;


    private final ConcurrentHashMap<Long, BigDecimal> globalStatsMap = new ConcurrentHashMap<>();
    private volatile List<ShowerStats> top50Cache = new ArrayList<>();
    private volatile boolean isRunning = true;
    private Thread syncThread;


    @PostConstruct
    public void init() {
        System.out.println(">>> 服务初始化: 正在预热数据...");
        warmUpMemory(); // 预热内存
        startAsyncProcessing(); // 启动异步处理线程
    }


    @PreDestroy
    public void destroy() {
        isRunning = false;
        if (syncThread != null) syncThread.interrupt(); // 中断线程
    }


    @Override
    public List<ShowerStats> getTop50Streamers() {
        return top50Cache;
    }


    private void warmUpMemory() {
        List<ShowerStats> dbStats = rewardDao.selectAllStats();
        for (ShowerStats stats : dbStats) {
            globalStatsMap.put(stats.getShowerId(), stats.getTotalAmount());
        }
        refreshTop50(); // 刷新Top 50缓存
        System.out.println(">>> 预热完成. 已加载被打赏者数量: " + globalStatsMap.size());
    }


    private void startAsyncProcessing() {
        syncThread = new Thread(() -> {
            int BATCH_SIZE = 5000; // 每次处理的批量大小
            while (isRunning) {
                try {
                    processNextBatch(BATCH_SIZE);
                } catch (Exception e) {
                    e.printStackTrace();
                    try { Thread.sleep(2000); } catch (InterruptedException ex) {} // 出错时等待2秒
                }
            }
        }, "Stream-Sync-Thread");
        syncThread.start();
    }


    private void processNextBatch(int batchSize) throws InterruptedException {
        // 获取上次处理到的记录ID
        Long lastId = rewardDao.selectLastProcessedId();
        if (lastId == null) lastId = 0L;

        // 从上次的ID开始，批量获取新的打赏记录
        List<ShowerRewardRecord> records = rewardDao.selectBatchAfterId(lastId, batchSize);

        // 如果没有新纪录，则等待1秒
        if (records.isEmpty()) {
            Thread.sleep(1000);
            return;
        }

        // 在内存中聚合当前批次的打赏金额
        Map<Long, BigDecimal> batchUpdates = new HashMap<>();
        for (ShowerRewardRecord record : records) {
            batchUpdates.merge(record.getShowerId(), record.getAmount(), BigDecimal::add);
        }

        // 将聚合结果转换为ShowerStats列表，用于数据库更新
        List<ShowerStats> updateList = batchUpdates.entrySet().stream()
                .map(e -> {
                    ShowerStats s = new ShowerStats();
                    s.setShowerId(e.getKey());
                    s.setTotalAmount(e.getValue());
                    return s;
                }).collect(Collectors.toList());

        // 获取当前批次最后一条记录的ID
        Long newLastId = records.get(records.size() - 1).getId();

        // 使用编程式事务，保证数据库操作的原子性
        transactionTemplate.executeWithoutResult(status -> {
            if (!updateList.isEmpty()) {
                // 批量更新或插入统计表
                rewardDao.upsertStatsBatch(updateList);
            }
            // 更新处理进度
            rewardDao.updateProgress(newLastId);
        });

        // 更新全局内存统计Map
        for (Map.Entry<Long, BigDecimal> entry : batchUpdates.entrySet()) {
            globalStatsMap.merge(entry.getKey(), entry.getValue(), BigDecimal::add);
        }

        refreshTop50();
        System.out.println(">>> 已处理批次，ID至: " + newLastId);
    }


    private void refreshTop50() {
        List<ShowerStats> sorted = globalStatsMap.entrySet().stream()
                .sorted(Map.Entry.<Long, BigDecimal>comparingByValue().reversed()) // 按金额降序排序
                .limit(50) // 取前50
                .map(e -> {
                    ShowerStats s = new ShowerStats();
                    s.setShowerId(e.getKey());
                    s.setTotalAmount(e.getValue());
                    return s;
                })
                .collect(Collectors.toList());
        this.top50Cache = sorted; // 更新缓存
    }
}
