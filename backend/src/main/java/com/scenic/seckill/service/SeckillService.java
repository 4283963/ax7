package com.scenic.seckill.service;

import com.scenic.seckill.dto.SeckillRequest;
import com.scenic.seckill.dto.SeckillResponse;
import com.scenic.seckill.dto.VerifyResponse;
import com.scenic.seckill.entity.Ticket;
import com.scenic.seckill.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SeckillService {

    private final StringRedisTemplate redisTemplate;
    private final TicketRepository ticketRepository;

    @Value("${seckill.stock-key}")
    private String stockKey;

    @Value("${seckill.total-stock}")
    private int totalStock;

    @Value("${seckill.sale-start-hour}")
    private int saleStartHour;

    @Transactional
    public SeckillResponse buyTicket(SeckillRequest request) {
        String idCard = request.getIdCard();
        String holderName = request.getHolderName();

        if (idCard == null || idCard.length() != 18) {
            return SeckillResponse.fail("身份证号格式不正确");
        }
        if (holderName == null || holderName.isBlank()) {
            return SeckillResponse.fail("姓名不能为空");
        }

        LocalDateTime now = LocalDateTime.now();
        if (now.getHour() < saleStartHour) {
            return SeckillResponse.fail("秒杀尚未开始，每天" + saleStartHour + ":00开放");
        }

        Long remaining = redisTemplate.opsForValue().decrement(stockKey);
        if (remaining == null) {
            redisTemplate.opsForValue().set(stockKey, String.valueOf(totalStock));
            remaining = redisTemplate.opsForValue().decrement(stockKey);
        }
        if (remaining < 0) {
            redisTemplate.opsForValue().increment(stockKey);
            return SeckillResponse.fail("已售罄，请明天再来");
        }

        try {
            LocalDateTime saleDate = LocalDate.now().atStartOfDay();
            if (ticketRepository.findByIdCardAndSaleDateAndStatus(idCard, saleDate, Ticket.TicketStatus.VALID).isPresent()) {
                redisTemplate.opsForValue().increment(stockKey);
                return SeckillResponse.fail("您今天已抢到一张票，不可重复抢票");
            }

            Ticket ticket = Ticket.builder()
                    .idCard(idCard)
                    .holderName(holderName)
                    .saleDate(saleDate)
                    .createdAt(LocalDateTime.now())
                    .status(Ticket.TicketStatus.VALID)
                    .build();
            ticketRepository.save(ticket);

            log.info("用户 {} (身份证: {}***{}) 抢票成功，剩余库存: {}", holderName,
                    idCard.substring(0, 3), idCard.substring(15), remaining);

            return SeckillResponse.ok("抢票成功！请在景区入口刷身份证入园", ticket.getId());
        } catch (Exception e) {
            redisTemplate.opsForValue().increment(stockKey);
            log.error("抢票异常，回补库存", e);
            return SeckillResponse.fail("系统繁忙，请重试");
        }
    }

    @Transactional
    public VerifyResponse verifyTicket(String idCard) {
        if (idCard == null || idCard.length() != 18) {
            return VerifyResponse.reject("身份证号格式不正确");
        }

        LocalDateTime saleDate = LocalDate.now().atStartOfDay();
        var ticketOpt = ticketRepository.findByIdCardAndSaleDateAndStatus(
                idCard, saleDate, Ticket.TicketStatus.VALID);

        if (ticketOpt.isEmpty()) {
            log.warn("闸机验票失败：身份证 {}***{} 无有效门票", idCard.substring(0, 3), idCard.substring(15));
            return VerifyResponse.reject("未找到有效门票");
        }

        Ticket ticket = ticketOpt.get();
        ticket.setStatus(Ticket.TicketStatus.USED);
        ticketRepository.save(ticket);

        log.info("闸机验票通过：{} (身份证: {}***{}), 门票ID: {}", ticket.getHolderName(),
                idCard.substring(0, 3), idCard.substring(15), ticket.getId());

        return VerifyResponse.pass(ticket.getHolderName(), ticket.getId());
    }

    public long getRemainingStock() {
        String val = redisTemplate.opsForValue().get(stockKey);
        if (val == null) {
            return totalStock;
        }
        return Math.max(0, Long.parseLong(val));
    }

    public void resetStock() {
        redisTemplate.opsForValue().set(stockKey, String.valueOf(totalStock));
        log.info("秒杀库存已重置为: {}", totalStock);
    }

    public List<Map<String, String>> getTodayWhitelist() {
        LocalDateTime saleDate = LocalDate.now().atStartOfDay();
        List<Ticket> tickets = ticketRepository.findBySaleDateAndStatus(saleDate, Ticket.TicketStatus.VALID);
        return tickets.stream()
                .map(t -> Map.of(
                        "idCard", t.getIdCard(),
                        "holderName", t.getHolderName(),
                        "ticketId", String.valueOf(t.getId())
                ))
                .collect(Collectors.toList());
    }

    public VerifyResponse offlineVerifyAndMarkUsed(String idCard) {
        LocalDateTime saleDate = LocalDate.now().atStartOfDay();
        var ticketOpt = ticketRepository.findByIdCardAndSaleDateAndStatus(
                idCard, saleDate, Ticket.TicketStatus.VALID);

        if (ticketOpt.isEmpty()) {
            return VerifyResponse.reject("未找到有效门票");
        }

        Ticket ticket = ticketOpt.get();
        ticket.setStatus(Ticket.TicketStatus.USED);
        ticketRepository.save(ticket);

        log.info("[离线补登] 身份证 {}***{} 已补登为已使用, 门票ID: {}",
                idCard.substring(0, 3), idCard.substring(15), ticket.getId());

        return VerifyResponse.pass(ticket.getHolderName(), ticket.getId());
    }
}
