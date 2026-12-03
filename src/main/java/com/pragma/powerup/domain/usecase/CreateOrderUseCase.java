package com.pragma.powerup.domain.usecase;

import com.pragma.powerup.domain.api.ICreateOrderServicePort;
import com.pragma.powerup.domain.exception.DishNotFoundException;
import com.pragma.powerup.domain.exception.InvalidOrderDataException;
import com.pragma.powerup.domain.exception.OrderInProgressException;
import com.pragma.powerup.domain.exception.RestaurantNotFoundException;
import com.pragma.powerup.domain.model.DishModel;
import com.pragma.powerup.domain.model.OrderDishModel;
import com.pragma.powerup.domain.model.OrderModel;
import com.pragma.powerup.domain.model.OrderStatus;
import com.pragma.powerup.domain.spi.IDishPersistencePort;
import com.pragma.powerup.domain.spi.IOrderPersistencePort;
import com.pragma.powerup.domain.spi.IRestaurantPersistencePort;
import com.pragma.powerup.domain.spi.ITraceabilityPort;
import com.pragma.powerup.domain.validation.OrderValidator;

import java.time.Clock;
import java.time.LocalDateTime;

import static com.pragma.powerup.domain.util.DishConstants.DISH_NOT_FOUND_MESSAGE;
import static com.pragma.powerup.domain.util.DishConstants.RESTAURANT_NOT_FOUND_MESSAGE;
import static com.pragma.powerup.domain.util.OrderConstants.DISH_NOT_AVAILABLE_MESSAGE;
import static com.pragma.powerup.domain.util.OrderConstants.DISH_NOT_FROM_RESTAURANT_MESSAGE;
import static com.pragma.powerup.domain.util.OrderConstants.ORDER_IN_PROGRESS_MESSAGE;

public class CreateOrderUseCase implements ICreateOrderServicePort {

    private final IOrderPersistencePort orderPersistencePort;
    private final IRestaurantPersistencePort restaurantPersistencePort;
    private final IDishPersistencePort dishPersistencePort;
    private final OrderValidator orderValidator;
    private final ITraceabilityPort traceabilityPort;
    private final Clock clock;

    public CreateOrderUseCase(IOrderPersistencePort orderPersistencePort,
                              IRestaurantPersistencePort restaurantPersistencePort,
                              IDishPersistencePort dishPersistencePort,
                              OrderValidator orderValidator, ITraceabilityPort traceabilityPort, Clock clock) {
        this.orderPersistencePort = orderPersistencePort;
        this.restaurantPersistencePort = restaurantPersistencePort;
        this.dishPersistencePort = dishPersistencePort;
        this.orderValidator = orderValidator;
        this.traceabilityPort = traceabilityPort;
        this.clock = clock;
    }

    @Override
    public OrderModel createOrder(OrderModel order, Long clientId) {
        orderValidator.validate(order);

        if (orderPersistencePort.existsByClientIdAndStatusIn(clientId, OrderStatus.inProgress())) {
            throw new OrderInProgressException(ORDER_IN_PROGRESS_MESSAGE);
        }

        if (restaurantPersistencePort.findById(order.getRestaurantId()).isEmpty()) {
            throw new RestaurantNotFoundException(RESTAURANT_NOT_FOUND_MESSAGE);
        }

        for (OrderDishModel orderDish : order.getDishes()) {
            validateDishBelongsToRestaurant(orderDish.getDishId(), order.getRestaurantId());
        }

        order.setClientId(clientId);
        order.setStatus(OrderStatus.PENDING);
        order.setDate(LocalDateTime.now(clock));
        order.setEmployeeId(null);

        OrderModel saved = orderPersistencePort.saveOrder(order);

        traceabilityPort.registerStateChange(saved.getId(), saved.getClientId(),
                saved.getRestaurantId(), null,
                null, saved.getStatus().name());

        return saved;
    }

    private void validateDishBelongsToRestaurant(Long dishId, Long restaurantId) {
        DishModel dish = dishPersistencePort.findById(dishId)
                .orElseThrow(() -> new DishNotFoundException(DISH_NOT_FOUND_MESSAGE));

        if (!restaurantId.equals(dish.getRestaurantId())) {
            throw new InvalidOrderDataException(DISH_NOT_FROM_RESTAURANT_MESSAGE);
        }

        if (!Boolean.TRUE.equals(dish.getActive())) {
            throw new InvalidOrderDataException(DISH_NOT_AVAILABLE_MESSAGE);
        }
    }
}
