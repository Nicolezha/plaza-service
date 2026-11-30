package com.pragma.powerup.domain.usecase;

import com.pragma.powerup.domain.exception.EmployeeNotAssignedException;
import com.pragma.powerup.domain.exception.InvalidOrderDataException;
import com.pragma.powerup.domain.exception.InvalidPaginationException;
import com.pragma.powerup.domain.model.OrderModel;
import com.pragma.powerup.domain.model.OrderStatus;
import com.pragma.powerup.domain.model.PageModel;
import com.pragma.powerup.domain.spi.IEmployeeRestaurantPersistencePort;
import com.pragma.powerup.domain.spi.IOrderPersistencePort;
import com.pragma.powerup.domain.validation.PaginationValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.pragma.powerup.domain.util.EmployeeConstants.EMPLOYEE_NOT_ASSIGNED_MESSAGE;
import static com.pragma.powerup.domain.util.OrderConstants.STATUS_REQUIRED_MESSAGE;
import static com.pragma.powerup.domain.util.PaginationConstants.SIZE_INVALID_MESSAGE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderQueryUseCaseTest {

    private static final Long RESTAURANT_ID = 10L;
    private static final Long EMPLOYEE_ID = 30L;

    @Mock
    private IOrderPersistencePort orderPersistencePort;

    @Mock
    private IEmployeeRestaurantPersistencePort employeeRestaurantPersistencePort;

    @Mock
    private PaginationValidator paginationValidator;

    @InjectMocks
    private OrderQueryUseCase orderQueryUseCase;

    @Test
    void getOrdersByStatusShouldReturnOrdersOfTheEmployeeRestaurant() {
        PageModel<OrderModel> page = new PageModel<>(List.of(new OrderModel()), 0, 10, 1, 1);
        when(employeeRestaurantPersistencePort.findRestaurantIdByEmployeeId(EMPLOYEE_ID))
                .thenReturn(Optional.of(RESTAURANT_ID));
        when(orderPersistencePort.findByRestaurantIdAndStatus(RESTAURANT_ID, OrderStatus.PENDING, 0, 10))
                .thenReturn(page);

        PageModel<OrderModel> result = orderQueryUseCase.getOrdersByStatus(OrderStatus.PENDING, EMPLOYEE_ID, 0, 10);

        assertSame(page, result);
        verify(paginationValidator).validatePagination(0, 10);
    }

    @Test
    void getOrdersByStatusShouldThrowWhenPaginationIsInvalid() {
        doThrow(new InvalidPaginationException(SIZE_INVALID_MESSAGE))
                .when(paginationValidator).validatePagination(0, 0);

        InvalidPaginationException ex = assertThrows(InvalidPaginationException.class,
                () -> orderQueryUseCase.getOrdersByStatus(OrderStatus.PENDING, EMPLOYEE_ID, 0, 0));

        assertEquals(SIZE_INVALID_MESSAGE, ex.getMessage());
        verifyNoInteractions(employeeRestaurantPersistencePort, orderPersistencePort);
    }

    @Test
    void getOrdersByStatusShouldThrowWhenStatusIsNull() {
        InvalidOrderDataException ex = assertThrows(InvalidOrderDataException.class,
                () -> orderQueryUseCase.getOrdersByStatus(null, EMPLOYEE_ID, 0, 10));

        assertEquals(STATUS_REQUIRED_MESSAGE, ex.getMessage());
        verifyNoInteractions(employeeRestaurantPersistencePort, orderPersistencePort);
    }

    @Test
    void getOrdersByStatusShouldThrowWhenEmployeeIsNotAssignedToARestaurant() {
        when(employeeRestaurantPersistencePort.findRestaurantIdByEmployeeId(EMPLOYEE_ID))
                .thenReturn(Optional.empty());

        EmployeeNotAssignedException ex = assertThrows(EmployeeNotAssignedException.class,
                () -> orderQueryUseCase.getOrdersByStatus(OrderStatus.PENDING, EMPLOYEE_ID, 0, 10));

        assertEquals(EMPLOYEE_NOT_ASSIGNED_MESSAGE, ex.getMessage());
        verifyNoInteractions(orderPersistencePort);
    }
}
