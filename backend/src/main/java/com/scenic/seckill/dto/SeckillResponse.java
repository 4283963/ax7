package com.scenic.seckill.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeckillResponse {

    private boolean success;
    private String message;
    private Long ticketId;

    public static SeckillResponse ok(String message, Long ticketId) {
        return SeckillResponse.builder()
                .success(true)
                .message(message)
                .ticketId(ticketId)
                .build();
    }

    public static SeckillResponse fail(String message) {
        return SeckillResponse.builder()
                .success(false)
                .message(message)
                .ticketId(null)
                .build();
    }
}
