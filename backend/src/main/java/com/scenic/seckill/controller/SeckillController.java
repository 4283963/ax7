package com.scenic.seckill.controller;

import com.scenic.seckill.dto.SeckillRequest;
import com.scenic.seckill.dto.SeckillResponse;
import com.scenic.seckill.dto.VerifyResponse;
import com.scenic.seckill.service.SeckillService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/seckill")
@RequiredArgsConstructor
public class SeckillController {

    private final SeckillService seckillService;

    @PostMapping("/buy")
    public ResponseEntity<SeckillResponse> buyTicket(@RequestBody SeckillRequest request) {
        SeckillResponse response = seckillService.buyTicket(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/verify")
    public ResponseEntity<VerifyResponse> verifyTicket(@RequestBody Map<String, String> body) {
        String idCard = body.get("idCard");
        VerifyResponse response = seckillService.verifyTicket(idCard);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/stock")
    public ResponseEntity<Map<String, Object>> getStock() {
        long remaining = seckillService.getRemainingStock();
        return ResponseEntity.ok(Map.of(
                "remaining", remaining,
                "message", remaining > 0 ? "还有余票" : "已售罄"
        ));
    }

    @PostMapping("/reset")
    public ResponseEntity<Map<String, String>> resetStock() {
        seckillService.resetStock();
        return ResponseEntity.ok(Map.of("message", "库存已重置"));
    }

    @GetMapping("/whitelist")
    public ResponseEntity<List<Map<String, String>>> getWhitelist() {
        List<Map<String, String>> whitelist = seckillService.getTodayWhitelist();
        return ResponseEntity.ok(whitelist);
    }

    @PostMapping("/offline-verify")
    public ResponseEntity<VerifyResponse> offlineVerify(@RequestBody Map<String, String> body) {
        String idCard = body.get("idCard");
        VerifyResponse response = seckillService.offlineVerifyAndMarkUsed(idCard);
        return ResponseEntity.ok(response);
    }
}
