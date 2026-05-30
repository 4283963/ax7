package com.scenic.seckill.config;

import com.scenic.seckill.entity.Attraction;
import com.scenic.seckill.repository.AttractionRepository;
import com.scenic.seckill.service.CrowdMonitorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class AttractionDataConfig {

    private final AttractionRepository attractionRepository;
    private final CrowdMonitorService crowdMonitorService;

    private static final List<AttractionInitData> INIT_DATA = List.of(
            new AttractionInitData("cable-car", "山顶缆车", 200, "登顶观光缆车，单次限乘200人"),
            new AttractionInitData("museum", "景区博物馆", 500, "历史文化展厅，最大承载500人"),
            new AttractionInitData("glass-bridge", "玻璃栈道", 150, "悬崖玻璃观景栈道，限流150人"),
            new AttractionInitData("waterfall", "瀑布观景台", 300, "天然瀑布观赏区，承载300人"),
            new AttractionInitData("temple", "古寺禅院", 400, "千年古刹，最大承载400人")
    );

    @Bean
    public CommandLineRunner initAttractions() {
        return args -> {
            for (AttractionInitData data : INIT_DATA) {
                if (attractionRepository.findByCode(data.code).isEmpty()) {
                    Attraction attraction = Attraction.builder()
                            .code(data.code)
                            .name(data.name)
                            .maxCapacity(data.maxCapacity)
                            .description(data.description)
                            .build();
                    attractionRepository.save(attraction);
                    log.info("初始化景点: [{}] 承载量: {}", data.name, data.maxCapacity);
                }
                crowdMonitorService.initCounter(data.code);
            }
            log.info("===== 景点数据初始化完成，共 {} 个景点 =====", INIT_DATA.size());
        };
    }

    private static class AttractionInitData {
        final String code;
        final String name;
        final int maxCapacity;
        final String description;

        AttractionInitData(String code, String name, int maxCapacity, String description) {
            this.code = code;
            this.name = name;
            this.maxCapacity = maxCapacity;
            this.description = description;
        }
    }
}
