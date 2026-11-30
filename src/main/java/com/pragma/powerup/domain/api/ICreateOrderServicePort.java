package com.pragma.powerup.domain.api;

import com.pragma.powerup.domain.model.OrderModel;

public interface ICreateOrderServicePort {

    void createOrder(OrderModel order, Long clientId);
}
