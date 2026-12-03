package com.pragma.powerup.domain.spi;

public interface ITraceabilityPort {

    void registerStateChange(Long orderId, Long clientId, Long restaurantId,
                             Long employeeId, String previousStatus, String newStatus);
}
