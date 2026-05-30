package com.scenic.seckill.controller;

import com.scenic.seckill.entity.CongestionAlert;
import com.scenic.seckill.entity.AttractionCheckin;
import com.scenic.seckill.service.CrowdMonitorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/attraction")
@RequiredArgsConstructor
public class AttractionController {

    private final CrowdMonitorService crowdMonitorService;

    @PostMapping("/checkin")
    public ResponseEntity<Map<String, Object>> checkin(@RequestBody Map<String, String> body) {
        String attractionCode = body.get("attractionCode");
        String idCard = body.get("idCard");
        String direction = body.getOrDefault("direction", "ENTER");

        AttractionCheckin.CheckinDirection dir = "EXIT".equalsIgnoreCase(direction)
                ? AttractionCheckin.CheckinDirection.EXIT
                : AttractionCheckin.CheckinDirection.ENTER;

        Map<String, Object> result = crowdMonitorService.checkin(attractionCode, idCard, dir);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/monitor")
    public ResponseEntity<List<Map<String, Object>>> getMonitorData() {
        List<Map<String, Object>> data = crowdMonitorService.getMonitorData();
        return ResponseEntity.ok(data);
    }

    @GetMapping("/alerts")
    public ResponseEntity<List<CongestionAlert>> getActiveAlerts() {
        List<CongestionAlert> alerts = crowdMonitorService.getActiveAlerts();
        return ResponseEntity.ok(alerts);
    }

    @GetMapping("/alerts/today")
    public ResponseEntity<List<CongestionAlert>> getTodayAlerts() {
        List<CongestionAlert> alerts = crowdMonitorService.getTodayAlerts();
        return ResponseEntity.ok(alerts);
    }

    @PostMapping("/counters/reset")
    public ResponseEntity<Map<String, String>> resetCounters() {
        crowdMonitorService.resetAllCounters();
        return ResponseEntity.ok(Map.of("message", "所有景点人数计数器已重置"));
    }
}
