package com.pragma.powerup.infrastructure.out.jpa.adapter;

import com.pragma.powerup.domain.exception.OrderNotFoundException;
import com.pragma.powerup.domain.model.OrderModel;
import com.pragma.powerup.domain.model.OrderStatus;
import com.pragma.powerup.domain.model.PageModel;
import com.pragma.powerup.domain.spi.IOrderPersistencePort;
import com.pragma.powerup.infrastructure.out.jpa.entity.OrderEntity;
import com.pragma.powerup.infrastructure.out.jpa.mapper.IOrderEntityMapper;
import com.pragma.powerup.infrastructure.out.jpa.repository.IOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static com.pragma.powerup.domain.util.OrderConstants.ORDER_NOT_FOUND_MESSAGE;

@RequiredArgsConstructor
public class OrderJpaAdapter implements IOrderPersistencePort {

    private final IOrderRepository orderRepository;
    private final IOrderEntityMapper orderEntityMapper;

    @Override
    public OrderModel saveOrder(OrderModel order) {
        OrderEntity orderEntity = orderRepository.save(orderEntityMapper.toOrderEntity(order));
        return orderEntityMapper.toOrderModel(orderEntity);
    }

    @Override
    public boolean existsByClientIdAndStatusIn(Long clientId, List<OrderStatus> statuses) {
        return orderRepository.existsByClientIdAndStatusIn(clientId, statuses);
    }

    @Override
    public PageModel<OrderModel> findByRestaurantIdAndStatus(Long restaurantId, OrderStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("date").ascending());

        Page<OrderEntity> result = orderRepository.findByRestaurant_IdAndStatus(restaurantId, status, pageable);

        List<OrderModel> content = result.getContent().stream()
                .map(orderEntityMapper::toOrderModel)
                .toList();

        return new PageModel<>(content, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @Override
    public Optional<OrderModel> findById(Long orderId) {
        return orderRepository.findById(orderId).map(orderEntityMapper::toOrderModel);
    }

    @Override
    public OrderModel updateOrder(OrderModel order) {
        OrderEntity orderEntity = orderRepository.findById(order.getId())
                .orElseThrow(() -> new OrderNotFoundException(ORDER_NOT_FOUND_MESSAGE));

        orderEntity.setStatus(order.getStatus());
        orderEntity.setEmployeeId(order.getEmployeeId());
        orderEntity.setPin(order.getPin());

        return orderEntityMapper.toOrderModel(orderRepository.save(orderEntity));
    }
}
