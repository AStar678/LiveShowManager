package com.bjtu.homework.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.util.Date;


@Data
public class ShowerRewardRecord {
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 被打赏者ID
     */
    private Long showerId;
    /**
     * 打赏者ID
     */
    private Long tipperId;
    /**
     * 打赏金额
     */
    private BigDecimal amount;
    /**
     * 创建时间
     */
    private Date createTime;
}
