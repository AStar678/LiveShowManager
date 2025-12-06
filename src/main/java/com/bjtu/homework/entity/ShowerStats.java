package com.bjtu.homework.entity;

import lombok.Data;
import java.math.BigDecimal;


@Data
public class ShowerStats {
    /**
     * 被打赏者ID
     */
    private Long showerId;
    /**
     * 总金额
     */
    private BigDecimal totalAmount;
}
