package com.scenic.seckill.config;

import com.scenic.seckill.service.SeckillService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class StockInitializer implements CommandLineRunner {

    private final SeckillService seckillService;

    @Override
    public void run(String... args) {
        seckillService.resetStock();
        log.info("===== 景区门票秒杀系统启动完成 =====");
    }
}
