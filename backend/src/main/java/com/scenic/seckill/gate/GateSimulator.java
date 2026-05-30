package com.scenic.seckill.gate;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class GateSimulator implements CommandLineRunner {

    private static final String BASE_URL = "http://localhost:8080/api/seckill";
    private static final String VERIFY_URL = BASE_URL + "/verify";
    private static final String WHITELIST_URL = BASE_URL + "/whitelist";
    private static final String OFFLINE_VERIFY_URL = BASE_URL + "/offline-verify";
    private static final String ATTRACTION_BASE_URL = "http://localhost:8080/api/attraction";

    private static final int HARD_TIMEOUT_MS = 2000;
    private static final int CONSECUTIVE_FAILURES_THRESHOLD = 3;

    private static final String[] TEST_ID_CARDS = {
            "110101199001011234",
            "310101198805052345",
            "440301199512126789",
            "500101200003038901",
            "330101199707074567"
    };

    private static final String[] ATTRACTION_CODES = {
            "cable-car", "museum", "glass-bridge", "waterfall", "temple"
    };

    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(4);
    private final RestTemplate restTemplate;

    private final Map<String, String> localWhitelist = new ConcurrentHashMap<>();
    private final List<String> offlinePassedQueue = new ArrayList<>();
    private final Random random = new Random();

    private volatile boolean offlineMode = false;
    private volatile int consecutiveFailures = 0;

    public GateSimulator() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(HARD_TIMEOUT_MS);
        factory.setReadTimeout(HARD_TIMEOUT_MS);
        this.restTemplate = new RestTemplate(factory);
        log.info("闸机 HTTP 客户端已配置硬超时: {}ms", HARD_TIMEOUT_MS);
    }

    @Override
    public void run(String... args) {
        scheduler.scheduleAtFixedRate(this::simulateGate, 10, 15, TimeUnit.SECONDS);
        scheduler.scheduleAtFixedRate(this::refreshWhitelist, 5, 60, TimeUnit.SECONDS);
        scheduler.scheduleAtFixedRate(this::syncOfflineRecords, 30, 30, TimeUnit.SECONDS);
        scheduler.scheduleAtFixedRate(this::simulateAttractionCheckin, 15, 8, TimeUnit.SECONDS);
        log.info("===== 闸机模拟器已启动，每15秒模拟一次刷身份证，每8秒模拟一次景点签到 =====");
    }

    private void simulateGate() {
        try {
            int index = (int) (System.currentTimeMillis() / 15000 % TEST_ID_CARDS.length);
            String idCard = TEST_ID_CARDS[index];

            String mode = offlineMode ? "[离线模式]" : "[在线模式]";
            log.info("{} 闸机模拟：正在刷身份证 {}***{} ...",
                    mode, idCard.substring(0, 3), idCard.substring(15));

            if (offlineMode) {
                handleOfflineVerify(idCard);
            } else {
                handleOnlineVerify(idCard);
            }
        } catch (Exception e) {
            log.error("闸机模拟异常: {}", e.getMessage());
        }
    }

    private void handleOnlineVerify(String idCard) {
        try {
            long start = System.currentTimeMillis();
            ResponseEntity<Map> response = restTemplate.postForEntity(
                    VERIFY_URL, Map.of("idCard", idCard), Map.class);
            long elapsed = System.currentTimeMillis() - start;

            consecutiveFailures = 0;
            Map body = response.getBody();

            if (body != null && Boolean.TRUE.equals(body.get("pass"))) {
                log.info("[在线模式] 闸机开闸 ✅ - {} (耗时: {}ms)", body.get("message"), elapsed);
            } else {
                log.info("[在线模式] 闸机拒绝 ❌ - {} (耗时: {}ms)",
                        body != null ? body.get("message") : "无响应", elapsed);
            }
        } catch (ResourceAccessException e) {
            handleOnlineFailure(idCard, "网络超时或连接失败");
        } catch (Exception e) {
            handleOnlineFailure(idCard, e.getMessage());
        }
    }

    private void handleOnlineFailure(String idCard, String reason) {
        consecutiveFailures++;
        log.warn("[在线模式] 验票请求失败 (连续 {} 次): {}", consecutiveFailures, reason);

        if (consecutiveFailures >= CONSECUTIVE_FAILURES_THRESHOLD) {
            log.error("⚠️  连续 {} 次验票失败，自动切换到【离线白名单模式】",
                    CONSECUTIVE_FAILURES_THRESHOLD);
            offlineMode = true;
            consecutiveFailures = 0;
        }

        log.info("自动降级：使用本地白名单校验身份证 {}***{}",
                idCard.substring(0, 3), idCard.substring(15));
        handleOfflineVerify(idCard);
    }

    private void handleOfflineVerify(String idCard) {
        String holderName = localWhitelist.get(idCard);
        if (holderName != null) {
            synchronized (offlinePassedQueue) {
                if (!offlinePassedQueue.contains(idCard)) {
                    offlinePassedQueue.add(idCard);
                }
            }
            log.info("[离线模式] 白名单匹配成功 ✅ - 开闸放行, 持票人: {} (网络恢复后自动补登)", holderName);
        } else {
            log.warn("[离线模式] 白名单无匹配 ❌ - 拒绝通行, 请联系工作人员");
        }

        attemptOnlineRecovery();
    }

    private void attemptOnlineRecovery() {
        try {
            long start = System.currentTimeMillis();
            restTemplate.getForEntity(BASE_URL + "/stock", Map.class);
            long elapsed = System.currentTimeMillis() - start;

            if (offlineMode) {
                log.info("✅ 网络恢复检测成功 (PING 耗时 {}ms)，即将切回在线模式", elapsed);
                offlineMode = false;
                consecutiveFailures = 0;
                log.info("===== 已从离线模式切换回在线模式 =====");
                syncOfflineRecords();
            }
        } catch (Exception e) {
            if (offlineMode) {
                log.debug("[离线模式] 网络仍未恢复，继续使用本地白名单: {}", e.getMessage());
            }
        }
    }

    private void refreshWhitelist() {
        try {
            ResponseEntity<List> response = restTemplate.getForEntity(WHITELIST_URL, List.class);
            List<Map<String, String>> whitelist = response.getBody();

            if (whitelist != null) {
                localWhitelist.clear();
                for (Map<String, String> entry : whitelist) {
                    localWhitelist.put(entry.get("idCard"), entry.get("holderName"));
                }
                log.info("本地白名单已刷新，共 {} 条有效记录", localWhitelist.size());
            }
        } catch (Exception e) {
            log.warn("刷新白名单失败，继续使用缓存的 {} 条记录: {}",
                    localWhitelist.size(), e.getMessage());
        }
    }

    private void syncOfflineRecords() {
        if (offlineMode) {
            return;
        }

        List<String> toSync;
        synchronized (offlinePassedQueue) {
            if (offlinePassedQueue.isEmpty()) {
                return;
            }
            toSync = new ArrayList<>(offlinePassedQueue);
            offlinePassedQueue.clear();
        }

        log.info("开始补登 {} 条离线放行记录...", toSync.size());
        int successCount = 0;

        for (String idCard : toSync) {
            try {
                ResponseEntity<Map> response = restTemplate.postForEntity(
                        OFFLINE_VERIFY_URL,
                        Map.of("idCard", idCard),
                        Map.class);
                Map body = response.getBody();
                if (body != null && Boolean.TRUE.equals(body.get("pass"))) {
                    successCount++;
                    log.debug("补登成功: {}***{}", idCard.substring(0, 3), idCard.substring(15));
                }
            } catch (Exception e) {
                log.warn("补登失败，重新入队: {}***{} - {}",
                        idCard.substring(0, 3), idCard.substring(15), e.getMessage());
                synchronized (offlinePassedQueue) {
                    offlinePassedQueue.add(idCard);
                }
            }
        }

        if (successCount > 0) {
            log.info("离线记录补登完成，成功 {} 条，剩余待补登 {} 条",
                    successCount, offlinePassedQueue.size());
        }
    }

    private void simulateAttractionCheckin() {
        try {
            String attractionCode = ATTRACTION_CODES[random.nextInt(ATTRACTION_CODES.length)];
            String idCard = TEST_ID_CARDS[random.nextInt(TEST_ID_CARDS.length)];
            boolean isEnter = random.nextDouble() < 0.75;
            String direction = isEnter ? "ENTER" : "EXIT";

            ResponseEntity<Map> response = restTemplate.postForEntity(
                    ATTRACTION_BASE_URL + "/checkin",
                    Map.of("attractionCode", attractionCode, "idCard", idCard, "direction", direction),
                    Map.class);

            Map body = response.getBody();
            if (body != null) {
                String action = isEnter ? "进入" : "离开";
                log.info("[景点模拟] 游客 {}***{} {} {} (当前 {}/{} {})",
                        idCard.substring(0, 3), idCard.substring(15),
                        action, body.get("attractionName"),
                        body.get("currentCount"), body.get("maxCapacity"),
                        Boolean.TRUE.equals(body.get("congested")) ? "⚠️拥堵" : "✅正常");
            }
        } catch (Exception e) {
            log.debug("景点签到模拟异常: {}", e.getMessage());
        }
    }
}
