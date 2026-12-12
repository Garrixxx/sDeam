package com.example.sdeam.service;

import com.example.sdeam.mapper.TradeMapper;
import org.springframework.scheduling.annotation.*;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
@EnableScheduling
public class OrderExpiry {
    private static final Logger LOG = LoggerFactory.getLogger(OrderExpiry.class);
    private final TradeMapper orders;
    private final TradeService trade;

    public OrderExpiry(TradeMapper orders, TradeService trade) {
        this.orders=orders;
        this.trade=trade;
    }

    @Scheduled(fixedDelayString="${trade.expiry.delay:30000}",initialDelayString="${trade.expiry.delay:30000}")
    public void cancelExpired() {
        for (var order:orders.expired()) {
            try { trade.expire(order.userId,order.orderId); }
            catch (RuntimeException ex) { LOG.error("Failed to expire order {}",order.orderId,ex); }
        }
    }
}
