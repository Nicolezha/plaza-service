package com.pragma.powerup.infrastructure.out.feign.dto.request;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
public class TraceabilityRequestDto {

    private Long orderId;
    private Long clientId;
    private Long employeeId;
    private Long restaurantId;
    private String previousStatus;
    private String newStatus;
}
