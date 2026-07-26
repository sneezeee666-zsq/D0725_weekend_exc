package com.nuist.exc.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Order {
    private Long id;
    private Long userId;
    private String orderNo;
    private String product;
    private BigDecimal amount;
    private Integer status;
    private LocalDateTime createTime;
}
