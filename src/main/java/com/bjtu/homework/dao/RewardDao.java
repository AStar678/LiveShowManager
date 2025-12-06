package com.bjtu.homework.dao;

import com.bjtu.homework.entity.ShowerRewardRecord;
import com.bjtu.homework.entity.ShowerStats;
import org.apache.ibatis.annotations.*;

import java.util.List;


@Mapper
public interface RewardDao {


    @Select("SELECT id, shower_id, amount FROM shower_reward_record WHERE id > #{lastId} ORDER BY id ASC LIMIT #{batchSize}")
    List<ShowerRewardRecord> selectBatchAfterId(@Param("lastId") Long lastId, @Param("batchSize") int batchSize);

    @Select("SELECT shower_id, total_amount FROM shower_stats")
    List<ShowerStats> selectAllStats();

    @Insert({
        "<script>",
        "INSERT INTO shower_stats (shower_id, total_amount) VALUES ",
        "<foreach collection='list' item='item' separator=','>",
        "(#{item.showerId}, #{item.totalAmount})",
        "</foreach>",
        "ON DUPLICATE KEY UPDATE total_amount = total_amount + VALUES(total_amount)",
        "</script>"
    })
    void upsertStatsBatch(@Param("list") List<ShowerStats> list);


    @Select("SELECT last_processed_id FROM data_sync_progress WHERE id = 1")
    Long selectLastProcessedId();


    @Update("UPDATE data_sync_progress SET last_processed_id = #{lastId}, update_time = NOW() WHERE id = 1")
    void updateProgress(@Param("lastId") Long lastId);
}
