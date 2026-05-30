package com.scenic.seckill.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "congestion_alerts", indexes = {
        @Index(name = "idx_alert_attraction", columnList = "attractionCode"),
        @Index(name = "idx_alert_time", columnList = "alertTime")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CongestionAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String attractionCode;

    @Column(nullable = false, length = 100)
    private String attractionName;

    @Column(nullable = false)
    private int currentCount;

    @Column(nullable = false)
    private int maxCapacity;

    @Column(nullable = false)
    private LocalDateTime alertTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AlertLevel level;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AlertStatus status;

    public enum AlertLevel {
        WARNING, CRITICAL
    }

    public enum AlertStatus {
        ACTIVE, RESOLVED
    }
}
