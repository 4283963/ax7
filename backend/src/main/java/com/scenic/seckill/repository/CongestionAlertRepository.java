package com.scenic.seckill.repository;

import com.scenic.seckill.entity.CongestionAlert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface CongestionAlertRepository extends JpaRepository<CongestionAlert, Long> {

    List<CongestionAlert> findByStatusOrderByAlertTimeDesc(CongestionAlert.AlertStatus status);

    List<CongestionAlert> findByAlertTimeBetweenOrderByAlertTimeDesc(LocalDateTime start, LocalDateTime end);

    List<CongestionAlert> findByAttractionCodeAndStatus(String attractionCode, CongestionAlert.AlertStatus status);
}
