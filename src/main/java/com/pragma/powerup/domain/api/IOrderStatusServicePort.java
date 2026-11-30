package com.pragma.powerup.domain.api;

import com.pragma.powerup.domain.model.OrderModel;

public interface IOrderStatusServicePort {

    OrderModel assignOrder(Long orderId, Long employeeId);

    OrderModel markOrderReady(Long orderId, Long employeeId);

    OrderModel markOrderDelivered(Long orderId, Long employeeId, String pin);

    OrderModel cancelOrder(Long orderId, Long clientId);
}
