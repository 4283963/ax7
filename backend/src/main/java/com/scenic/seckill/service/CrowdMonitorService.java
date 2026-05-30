package com.scenic.seckill.service;

import com.scenic.seckill.entity.Attraction;
import com.scenic.seckill.entity.AttractionCheckin;
import com.scenic.seckill.entity.CongestionAlert;
import com.scenic.seckill.repository.AttractionCheckinRepository;
import com.scenic.seckill.repository.AttractionRepository;
import com.scenic.seckill.repository.CongestionAlertRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class CrowdMonitorService {

    private static final String COUNT_KEY_PREFIX = "crowd:attraction:";

    private final StringRedisTemplate redisTemplate;
    private final AttractionRepository attractionRepository;
    private final AttractionCheckinRepository checkinRepository;
    private final CongestionAlertRepository congestionAlertRepository;

    @Transactional
    public Map<String, Object> checkin(String attractionCode, String idCard, AttractionCheckin.CheckinDirection direction) {
        Attraction attraction = attractionRepository.findByCode(attractionCode)
                .orElseThrow(() -> new IllegalArgumentException("景点不存在: " + attractionCode));

        AttractionCheckin checkin = AttractionCheckin.builder()
                .idCard(idCard)
                .attractionCode(attractionCode)
                .direction(direction)
                .checkinTime(LocalDateTime.now())
                .build();
        checkinRepository.save(checkin);

        String redisKey = COUNT_KEY_PREFIX + attractionCode;
        long currentCount;

        if (direction == AttractionCheckin.CheckinDirection.ENTER) {
            currentCount = redisTemplate.opsForValue().increment(redisKey);
            if (currentCount < 1) {
                redisTemplate.opsForValue().set(redisKey, "1");
                currentCount = 1;
            }
            log.info("游客 {}***{} 进入景点 [{}], 当前人数: {}", idCard.substring(0, 3),
                    idCard.substring(15), attraction.getName(), currentCount);
        } else {
            currentCount = redisTemplate.opsForValue().decrement(redisKey);
            if (currentCount < 0) {
                redisTemplate.opsForValue().set(redisKey, "0");
                currentCount = 0;
            }
            log.info("游客 {}***{} 离开景点 [{}], 当前人数: {}", idCard.substring(0, 3),
                    idCard.substring(15), attraction.getName(), currentCount);
        }

        boolean congested = false;
        CongestionAlert.AlertLevel alertLevel = null;

        if (direction == AttractionCheckin.CheckinDirection.ENTER && currentCount >= attraction.getMaxCapacity()) {
            congested = true;

            List<CongestionAlert> activeAlerts = congestionAlertRepository
                    .findByAttractionCodeAndStatus(attractionCode, CongestionAlert.AlertStatus.ACTIVE);

            if (currentCount >= attraction.getMaxCapacity() * 1.2) {
                alertLevel = CongestionAlert.AlertLevel.CRITICAL;
            } else {
                alertLevel = CongestionAlert.AlertLevel.WARNING;
            }

            final CongestionAlert.AlertLevel finalAlertLevel = alertLevel;
            if (activeAlerts.isEmpty() || activeAlerts.stream().noneMatch(a -> a.getLevel() == finalAlertLevel)) {
                CongestionAlert alert = CongestionAlert.builder()
                        .attractionCode(attractionCode)
                        .attractionName(attraction.getName())
                        .currentCount((int) currentCount)
                        .maxCapacity(attraction.getMaxCapacity())
                        .alertTime(LocalDateTime.now())
                        .level(alertLevel)
                        .status(CongestionAlert.AlertStatus.ACTIVE)
                        .build();
                congestionAlertRepository.save(alert);

                log.warn("⚠️ 拥堵预警！景点 [{}] 当前人数 {} 超过承载量 {}, 级别: {}",
                        attraction.getName(), currentCount, attraction.getMaxCapacity(), alertLevel);
            }
        }

        if (!congested) {
            List<CongestionAlert> activeAlerts = congestionAlertRepository
                    .findByAttractionCodeAndStatus(attractionCode, CongestionAlert.AlertStatus.ACTIVE);
            if (!activeAlerts.isEmpty()) {
                for (CongestionAlert alert : activeAlerts) {
                    alert.setStatus(CongestionAlert.AlertStatus.RESOLVED);
                }
                congestionAlertRepository.saveAll(activeAlerts);
                log.info("✅ 景点 [{}] 拥堵已缓解，预警已解除", attraction.getName());
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("attractionCode", attractionCode);
        result.put("attractionName", attraction.getName());
        result.put("currentCount", currentCount);
        result.put("maxCapacity", attraction.getMaxCapacity());
        result.put("congested", congested);
        if (alertLevel != null) {
            result.put("alertLevel", alertLevel.name());
        }
        return result;
    }

    public List<Map<String, Object>> getMonitorData() {
        List<Attraction> attractions = attractionRepository.findAll();
        return attractions.stream().map(attraction -> {
            String redisKey = COUNT_KEY_PREFIX + attraction.getCode();
            String countStr = redisTemplate.opsForValue().get(redisKey);
            long currentCount = countStr != null ? Math.max(0, Long.parseLong(countStr)) : 0;
            double loadRate = attraction.getMaxCapacity() > 0
                    ? (double) currentCount / attraction.getMaxCapacity() : 0;

            List<CongestionAlert> activeAlerts = congestionAlertRepository
                    .findByAttractionCodeAndStatus(attraction.getCode(), CongestionAlert.AlertStatus.ACTIVE);

            Map<String, Object> data = new HashMap<>();
            data.put("code", attraction.getCode());
            data.put("name", attraction.getName());
            data.put("maxCapacity", attraction.getMaxCapacity());
            data.put("currentCount", currentCount);
            data.put("loadRate", Math.round(loadRate * 1000.0) / 1000.0);
            data.put("congested", !activeAlerts.isEmpty());
            if (!activeAlerts.isEmpty()) {
                data.put("alertLevel", activeAlerts.get(0).getLevel().name());
            }
            return data;
        }).toList();
    }

    public List<CongestionAlert> getActiveAlerts() {
        return congestionAlertRepository.findByStatusOrderByAlertTimeDesc(CongestionAlert.AlertStatus.ACTIVE);
    }

    public List<CongestionAlert> getTodayAlerts() {
        LocalDateTime startOfDay = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime endOfDay = startOfDay.plusDays(1);
        return congestionAlertRepository.findByAlertTimeBetweenOrderByAlertTimeDesc(startOfDay, endOfDay);
    }

    public void resetAllCounters() {
        List<Attraction> attractions = attractionRepository.findAll();
        for (Attraction attraction : attractions) {
            redisTemplate.opsForValue().set(COUNT_KEY_PREFIX + attraction.getCode(), "0");
        }
        log.info("所有景点人数计数器已重置");
    }

    public void initCounter(String attractionCode) {
        redisTemplate.opsForValue().set(COUNT_KEY_PREFIX + attractionCode, "0");
    }
}
