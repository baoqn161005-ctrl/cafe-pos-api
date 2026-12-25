package com.cafepos.demo.report.dto;

import java.math.BigDecimal;

import com.cafepos.demo.order.entity.SalesChannel;

public record ChannelReportItem(
    SalesChannel salesChannel,
    long orderCount,
    BigDecimal totalRevenue,
    BigDecimal sharePercent
) {}
