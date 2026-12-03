package com.pragma.powerup.domain.usecase;

import com.pragma.powerup.domain.api.IOrderStatusServicePort;
import com.pragma.powerup.domain.exception.EmployeeNotAssignedException;
import com.pragma.powerup.domain.exception.InvalidOrderStatusException;
import com.pragma.powerup.domain.exception.OrderNotAssignedToEmployeeException;
import com.pragma.powerup.domain.exception.OrderNotFoundException;
import com.pragma.powerup.domain.exception.OrderNotFromClientException;
import com.pragma.powerup.domain.exception.OrderNotFromRestaurantException;
import com.pragma.powerup.domain.model.OrderModel;
import com.pragma.powerup.domain.model.OrderStatus;
import com.pragma.powerup.domain.spi.*;
import com.pragma.powerup.domain.validation.OrderValidator;

import static com.pragma.powerup.domain.util.EmployeeConstants.EMPLOYEE_NOT_ASSIGNED_MESSAGE;
import static com.pragma.powerup.domain.util.OrderConstants.ORDER_CANNOT_BE_CANCELLED_MESSAGE;
import static com.pragma.powerup.domain.util.OrderConstants.ORDER_IN_PREPARATION_NOT_ASSIGNED_TO_EMPLOYEE_MESSAGE;
import static com.pragma.powerup.domain.util.OrderConstants.ORDER_NOT_FOUND_MESSAGE;
import static com.pragma.powerup.domain.util.OrderConstants.ORDER_NOT_FROM_CLIENT_MESSAGE;
import static com.pragma.powerup.domain.util.OrderConstants.ORDER_NOT_FROM_EMPLOYEE_RESTAURANT_MESSAGE;
import static com.pragma.powerup.domain.util.OrderConstants.ORDER_NOT_IN_PREPARATION_MESSAGE;
import static com.pragma.powerup.domain.util.OrderConstants.ORDER_NOT_PENDING_MESSAGE;
import static com.pragma.powerup.domain.util.OrderConstants.ORDER_NOT_READY_MESSAGE;
import static com.pragma.powerup.domain.util.OrderConstants.ORDER_READY_MESSAGE;
import static com.pragma.powerup.domain.util.OrderConstants.ORDER_READY_NOT_ASSIGNED_TO_EMPLOYEE_MESSAGE;

public class OrderStatusUseCase implements IOrderStatusServicePort {

    private final IOrderPersistencePort orderPersistencePort;
    private final IEmployeeRestaurantPersistencePort employeeRestaurantPersistencePort;
    private final OrderValidator orderValidator;
    private final IPinGeneratorPort pinGeneratorPort;
    private final IUserClientPort userClientPort;
    private final INotificationPort notificationPort;
    private final ITraceabilityPort traceabilityPort;

    public OrderStatusUseCase(IOrderPersistencePort orderPersistencePort,
                              IEmployeeRestaurantPersistencePort employeeRestaurantPersistencePort,
                              OrderValidator orderValidator,
                              IPinGeneratorPort pinGeneratorPort,
                              IUserClientPort userClientPort,
                              INotificationPort notificationPort, ITraceabilityPort traceabilityPort) {
        this.orderPersistencePort = orderPersistencePort;
        this.employeeRestaurantPersistencePort = employeeRestaurantPersistencePort;
        this.orderValidator = orderValidator;
        this.pinGeneratorPort = pinGeneratorPort;
        this.userClientPort = userClientPort;
        this.notificationPort = notificationPort;
        this.traceabilityPort = traceabilityPort;
    }

    @Override
    public OrderModel assignOrder(Long orderId, Long employeeId) {
        OrderModel order = findOrderOfRestaurant(orderId, employeeId);

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new InvalidOrderStatusException(ORDER_NOT_PENDING_MESSAGE);
        }

        OrderStatus previous = order.getStatus();

        order.setEmployeeId(employeeId);
        order.setStatus(OrderStatus.IN_PREPARATION);

        OrderModel updated = orderPersistencePort.updateOrder(order);

        registerTraceability(updated, previous);

        return updated;
    }

    @Override
    public OrderModel markOrderReady(Long orderId, Long employeeId) {
        OrderModel order = findOrderOfRestaurant(orderId, employeeId);

        if (order.getStatus() != OrderStatus.IN_PREPARATION) {
            throw new InvalidOrderStatusException(ORDER_NOT_IN_PREPARATION_MESSAGE);
        }

        if (!employeeId.equals(order.getEmployeeId())) {
            throw new OrderNotAssignedToEmployeeException(ORDER_IN_PREPARATION_NOT_ASSIGNED_TO_EMPLOYEE_MESSAGE);
        }

        OrderStatus previous = order.getStatus();

        String phone = userClientPort.getUserPhone(order.getClientId());

        order.setPin(pinGeneratorPort.generatePin());
        order.setStatus(OrderStatus.READY);
        OrderModel updated = orderPersistencePort.updateOrder(order);

        notificationPort.notifyOrderReady(phone, ORDER_READY_MESSAGE + order.getPin());

        registerTraceability(updated, previous);
        return updated;
    }

    @Override
    public OrderModel markOrderDelivered(Long orderId, Long employeeId, String pin) {
        OrderModel order = findOrderOfRestaurant(orderId, employeeId);

        if (order.getStatus() != OrderStatus.READY) {
            throw new InvalidOrderStatusException(ORDER_NOT_READY_MESSAGE);
        }

        if (!employeeId.equals(order.getEmployeeId())) {
            throw new OrderNotAssignedToEmployeeException(ORDER_READY_NOT_ASSIGNED_TO_EMPLOYEE_MESSAGE);
        }

        OrderStatus previous = order.getStatus();

        orderValidator.validatePinOrder(order, pin);
        order.setStatus(OrderStatus.DELIVERED);

        OrderModel updated = orderPersistencePort.updateOrder(order);

        registerTraceability(updated, previous);

        return updated;
    }

    @Override
    public OrderModel cancelOrder(Long orderId, Long clientId) {
        OrderModel order = orderPersistencePort.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(ORDER_NOT_FOUND_MESSAGE));

        if (!clientId.equals(order.getClientId())) {
            throw new OrderNotFromClientException(ORDER_NOT_FROM_CLIENT_MESSAGE);
        }

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new InvalidOrderStatusException(ORDER_CANNOT_BE_CANCELLED_MESSAGE);
        }

        OrderStatus previous = order.getStatus();

        order.setStatus(OrderStatus.CANCELLED);

        OrderModel updated = orderPersistencePort.updateOrder(order);

        registerTraceability(updated, previous);

        return updated;
    }

    private Long findEmployeeRestaurantId(Long employeeId) {
        return employeeRestaurantPersistencePort.findRestaurantIdByEmployeeId(employeeId)
                .orElseThrow(() -> new EmployeeNotAssignedException(EMPLOYEE_NOT_ASSIGNED_MESSAGE));
    }

    private OrderModel findOrderOfRestaurant(Long orderId, Long employeeId) {
        Long restaurantId = findEmployeeRestaurantId(employeeId);

        OrderModel order = orderPersistencePort.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(ORDER_NOT_FOUND_MESSAGE));

        if (!restaurantId.equals(order.getRestaurantId())) {
            throw new OrderNotFromRestaurantException(ORDER_NOT_FROM_EMPLOYEE_RESTAURANT_MESSAGE);
        }

        return order;
    }

    private void registerTraceability(OrderModel order, OrderStatus previousStatus) {

        traceabilityPort.registerStateChange(order.getId(), order.getClientId(),
                order.getRestaurantId(), order.getEmployeeId(),
                previousStatus.name(), order.getStatus().name());
    }
}
