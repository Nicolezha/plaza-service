package com.pragma.powerup.application.handler.impl;

import com.pragma.powerup.application.dto.request.OrderRequestDto;
import com.pragma.powerup.application.dto.request.PageRequestDto;
import com.pragma.powerup.application.dto.response.OrderResponseDto;
import com.pragma.powerup.application.dto.response.PageResponseDto;
import com.pragma.powerup.application.handler.IOrderHandler;
import com.pragma.powerup.application.mapper.IOrderRequestMapper;
import com.pragma.powerup.application.mapper.IOrderResponseMapper;
import com.pragma.powerup.domain.api.ICreateOrderServicePort;
import com.pragma.powerup.domain.api.IOrderQueryServicePort;
import com.pragma.powerup.domain.api.IOrderStatusServicePort;
import com.pragma.powerup.domain.model.OrderModel;
import com.pragma.powerup.domain.model.OrderStatus;
import com.pragma.powerup.domain.model.PageModel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderHandler implements IOrderHandler {

    private final ICreateOrderServicePort createOrderServicePort;
    private final IOrderQueryServicePort orderQueryServicePort;
    private final IOrderStatusServicePort orderStatusServicePort;
    private final IOrderRequestMapper orderRequestMapper;
    private final IOrderResponseMapper orderResponseMapper;

    @Override
    public OrderResponseDto createOrder(OrderRequestDto orderRequestDto, Long clientId) {
        OrderModel order = orderRequestMapper.toOrder(orderRequestDto);

        return orderResponseMapper.toResponse(createOrderServicePort.createOrder(order, clientId));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseDto<OrderResponseDto> getOrdersByStatus(OrderStatus status, Long employeeId,
                                                               PageRequestDto pageRequestDto) {
        PageModel<OrderModel> pageModel = orderQueryServicePort.getOrdersByStatus(status, employeeId,
                pageRequestDto.getPage(), pageRequestDto.getSize());

        List<OrderResponseDto> content = pageModel.getContent().stream()
                .map(orderResponseMapper::toResponse)
                .toList();

        return new PageResponseDto<>(content, pageModel.getPage(), pageModel.getSize(),
                pageModel.getTotalElements(), pageModel.getTotalPages());
    }

    @Override
    public OrderResponseDto assignOrder(Long orderId, Long employeeId) {
        return orderResponseMapper.toResponse(orderStatusServicePort.assignOrder(orderId, employeeId));
    }

    @Override
    public OrderResponseDto markOrderReady(Long orderId, Long employeeId) {
        return orderResponseMapper.toResponse(orderStatusServicePort.markOrderReady(orderId, employeeId));
    }

    @Override
    public OrderResponseDto markOrderDelivered(Long orderId, Long employeeId, String pin) {
        return orderResponseMapper.toResponse(orderStatusServicePort.markOrderDelivered(orderId, employeeId, pin));
    }

    @Override
    public OrderResponseDto cancelOrder(Long orderId, Long clientId) {
        return orderResponseMapper.toResponse(orderStatusServicePort.cancelOrder(orderId, clientId));
    }
}
