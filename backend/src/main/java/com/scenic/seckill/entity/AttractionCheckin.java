package com.scenic.seckill.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "attraction_checkins", indexes = {
        @Index(name = "idx_checkin_attraction", columnList = "attractionCode"),
        @Index(name = "idx_checkin_idcard", columnList = "idCard")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttractionCheckin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 18)
    private String idCard;

    @Column(nullable = false, length = 50)
    private String attractionCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CheckinDirection direction;

    @Column(nullable = false)
    private LocalDateTime checkinTime;

    public enum CheckinDirection {
        ENTER, EXIT
    }
}
