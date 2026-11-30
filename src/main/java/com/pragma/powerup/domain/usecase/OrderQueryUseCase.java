package com.pragma.powerup.domain.usecase;

import com.pragma.powerup.domain.api.IOrderQueryServicePort;
import com.pragma.powerup.domain.exception.EmployeeNotAssignedException;
import com.pragma.powerup.domain.exception.InvalidOrderDataException;
import com.pragma.powerup.domain.model.OrderModel;
import com.pragma.powerup.domain.model.OrderStatus;
import com.pragma.powerup.domain.model.PageModel;
import com.pragma.powerup.domain.spi.IEmployeeRestaurantPersistencePort;
import com.pragma.powerup.domain.spi.IOrderPersistencePort;
import com.pragma.powerup.domain.validation.PaginationValidator;

import static com.pragma.powerup.domain.util.EmployeeConstants.EMPLOYEE_NOT_ASSIGNED_MESSAGE;
import static com.pragma.powerup.domain.util.OrderConstants.STATUS_REQUIRED_MESSAGE;

public class OrderQueryUseCase implements IOrderQueryServicePort {

    private final IOrderPersistencePort orderPersistencePort;
    private final IEmployeeRestaurantPersistencePort employeeRestaurantPersistencePort;
    private final PaginationValidator paginationValidator;

    public OrderQueryUseCase(IOrderPersistencePort orderPersistencePort,
                             IEmployeeRestaurantPersistencePort employeeRestaurantPersistencePort,
                             PaginationValidator paginationValidator) {
        this.orderPersistencePort = orderPersistencePort;
        this.employeeRestaurantPersistencePort = employeeRestaurantPersistencePort;
        this.paginationValidator = paginationValidator;
    }

    @Override
    public PageModel<OrderModel> getOrdersByStatus(OrderStatus status, Long employeeId, int page, int size) {
        paginationValidator.validatePagination(page, size);

        if (status == null) {
            throw new InvalidOrderDataException(STATUS_REQUIRED_MESSAGE);
        }

        Long restaurantId = employeeRestaurantPersistencePort.findRestaurantIdByEmployeeId(employeeId)
                .orElseThrow(() -> new EmployeeNotAssignedException(EMPLOYEE_NOT_ASSIGNED_MESSAGE));

        return orderPersistencePort.findByRestaurantIdAndStatus(restaurantId, status, page, size);
    }
}
