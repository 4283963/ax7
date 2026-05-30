package com.scenic.seckill.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerifyResponse {

    private boolean pass;
    private String message;
    private String holderName;
    private Long ticketId;

    public static VerifyResponse pass(String holderName, Long ticketId) {
        return VerifyResponse.builder()
                .pass(true)
                .message("验票通过，允许通行")
                .holderName(holderName)
                .ticketId(ticketId)
                .build();
    }

    public static VerifyResponse reject(String reason) {
        return VerifyResponse.builder()
                .pass(false)
                .message(reason)
                .holderName(null)
                .ticketId(null)
                .build();
    }
}
