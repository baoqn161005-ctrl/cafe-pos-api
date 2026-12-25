package com.cafepos.demo.shift.dto;

import java.math.BigDecimal;
import com.cafepos.demo.order.entity.SalesChannel;

public record ChannelSalesSummary(
    SalesChannel salesChannel,
    int orderCount,
    BigDecimal totalRevenue
) {}