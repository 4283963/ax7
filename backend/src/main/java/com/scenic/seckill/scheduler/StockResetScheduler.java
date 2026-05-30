package com.scenic.seckill.scheduler;

import com.scenic.seckill.service.SeckillService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class StockResetScheduler {

    private final SeckillService seckillService;

    @Scheduled(cron = "0 0 10 * * ?")
    public void resetDailyStock() {
        log.info("===== 每天10点重置秒杀库存 =====");
        seckillService.resetStock();
    }
}
