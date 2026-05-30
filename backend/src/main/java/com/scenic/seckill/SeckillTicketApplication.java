package com.scenic.seckill;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SeckillTicketApplication {

    public static void main(String[] args) {
        SpringApplication.run(SeckillTicketApplication.class, args);
    }
}
