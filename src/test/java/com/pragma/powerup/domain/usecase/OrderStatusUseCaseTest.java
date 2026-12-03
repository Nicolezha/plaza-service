package com.pragma.powerup.domain.usecase;

import com.pragma.powerup.domain.exception.EmployeeNotAssignedException;
import com.pragma.powerup.domain.exception.InvalidOrderPinException;
import com.pragma.powerup.domain.exception.InvalidOrderStatusException;
import com.pragma.powerup.domain.exception.MessagingServiceUnavailableException;
import com.pragma.powerup.domain.exception.OrderNotAssignedToEmployeeException;
import com.pragma.powerup.domain.exception.OrderNotFoundException;
import com.pragma.powerup.domain.exception.OrderNotFromClientException;
import com.pragma.powerup.domain.exception.OrderNotFromRestaurantException;
import com.pragma.powerup.domain.exception.TraceabilityServiceUnavailableException;
import com.pragma.powerup.domain.model.OrderModel;
import com.pragma.powerup.domain.model.OrderStatus;
import com.pragma.powerup.domain.spi.IEmployeeRestaurantPersistencePort;
import com.pragma.powerup.domain.spi.INotificationPort;
import com.pragma.powerup.domain.spi.IOrderPersistencePort;
import com.pragma.powerup.domain.spi.IPinGeneratorPort;
import com.pragma.powerup.domain.spi.ITraceabilityPort;
import com.pragma.powerup.domain.spi.IUserClientPort;
import com.pragma.powerup.domain.validation.OrderValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static com.pragma.powerup.domain.util.EmployeeConstants.EMPLOYEE_NOT_ASSIGNED_MESSAGE;
import static com.pragma.powerup.domain.util.OrderConstants.INVALID_ORDER_PIN_MESSAGE;
import static com.pragma.powerup.domain.util.OrderConstants.MESSAGING_SERVICE_UNAVAILABLE_MESSAGE;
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
import static com.pragma.powerup.domain.util.OrderConstants.TRACEABILITY_SERVICE_UNAVAILABLE_MESSAGE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderStatusUseCaseTest {

    private static final Long CLIENT_ID = 7L;
    private static final Long RESTAURANT_ID = 10L;
    private static final Long OTHER_RESTAURANT_ID = 20L;
    private static final Long EMPLOYEE_ID = 30L;
    private static final Long ORDER_ID = 100L;

    @Mock
    private IOrderPersistencePort orderPersistencePort;

    @Mock
    private IEmployeeRestaurantPersistencePort employeeRestaurantPersistencePort;

    @Mock
    private OrderValidator orderValidator;

    @Mock
    private IPinGeneratorPort pinGeneratorPort;

    @Mock
    private IUserClientPort userClientPort;

    @Mock
    private INotificationPort notificationPort;

    @Mock
    private ITraceabilityPort traceabilityPort;

    @InjectMocks
    private OrderStatusUseCase orderStatusUseCase;

    private OrderModel storedOrder(Long restaurantId, OrderStatus status) {
        OrderModel order = new OrderModel();
        order.setId(ORDER_ID);
        order.setClientId(CLIENT_ID);
        order.setRestaurantId(restaurantId);
        order.setStatus(status);
        return order;
    }

    private void givenEmployeeOfRestaurant() {
        when(employeeRestaurantPersistencePort.findRestaurantIdByEmployeeId(EMPLOYEE_ID))
                .thenReturn(Optional.of(RESTAURANT_ID));
    }

    @Test
    void assignOrderShouldSetEmployeeAndInPreparationWhenOrderIsPending() {
        OrderModel order = storedOrder(RESTAURANT_ID, OrderStatus.PENDING);
        givenEmployeeOfRestaurant();
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(orderPersistencePort.updateOrder(order)).thenReturn(order);

        OrderModel result = orderStatusUseCase.assignOrder(ORDER_ID, EMPLOYEE_ID);

        assertSame(order, result);
        assertEquals(EMPLOYEE_ID, result.getEmployeeId());
        assertEquals(OrderStatus.IN_PREPARATION, result.getStatus());
        verify(orderPersistencePort).updateOrder(order);
        verify(traceabilityPort).registerStateChange(ORDER_ID, CLIENT_ID, RESTAURANT_ID, EMPLOYEE_ID,
                "PENDING", "IN_PREPARATION");
    }

    @Test
    void assignOrderShouldThrowWhenEmployeeIsNotAssignedToARestaurant() {
        when(employeeRestaurantPersistencePort.findRestaurantIdByEmployeeId(EMPLOYEE_ID))
                .thenReturn(Optional.empty());

        EmployeeNotAssignedException ex = assertThrows(EmployeeNotAssignedException.class,
                () -> orderStatusUseCase.assignOrder(ORDER_ID, EMPLOYEE_ID));

        assertEquals(EMPLOYEE_NOT_ASSIGNED_MESSAGE, ex.getMessage());
        verifyNoInteractions(orderPersistencePort);
    }

    @Test
    void assignOrderShouldThrowWhenOrderDoesNotExist() {
        givenEmployeeOfRestaurant();
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.empty());

        OrderNotFoundException ex = assertThrows(OrderNotFoundException.class,
                () -> orderStatusUseCase.assignOrder(ORDER_ID, EMPLOYEE_ID));

        assertEquals(ORDER_NOT_FOUND_MESSAGE, ex.getMessage());
        verify(orderPersistencePort, never()).updateOrder(any());
        verifyNoInteractions(traceabilityPort);
    }

    @Test
    void assignOrderShouldThrowWhenOrderBelongsToAnotherRestaurant() {
        givenEmployeeOfRestaurant();
        when(orderPersistencePort.findById(ORDER_ID))
                .thenReturn(Optional.of(storedOrder(OTHER_RESTAURANT_ID, OrderStatus.PENDING)));

        OrderNotFromRestaurantException ex = assertThrows(OrderNotFromRestaurantException.class,
                () -> orderStatusUseCase.assignOrder(ORDER_ID, EMPLOYEE_ID));

        assertEquals(ORDER_NOT_FROM_EMPLOYEE_RESTAURANT_MESSAGE, ex.getMessage());
        verify(orderPersistencePort, never()).updateOrder(any());
        verifyNoInteractions(traceabilityPort);
    }

    @Test
    void assignOrderShouldThrowWhenOrderIsNotPending() {
        OrderModel order = storedOrder(RESTAURANT_ID, OrderStatus.IN_PREPARATION);
        order.setEmployeeId(99L);
        givenEmployeeOfRestaurant();
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.of(order));

        InvalidOrderStatusException ex = assertThrows(InvalidOrderStatusException.class,
                () -> orderStatusUseCase.assignOrder(ORDER_ID, EMPLOYEE_ID));

        assertEquals(ORDER_NOT_PENDING_MESSAGE, ex.getMessage());
        assertEquals(99L, order.getEmployeeId());
        verify(orderPersistencePort, never()).updateOrder(any());
        verifyNoInteractions(traceabilityPort);
    }

    @Test
    void markOrderReadyShouldGeneratePinPersistAndNotifyClientWhenOrderIsInPreparation() {
        OrderModel order = storedOrder(RESTAURANT_ID, OrderStatus.IN_PREPARATION);
        order.setClientId(CLIENT_ID);
        order.setEmployeeId(EMPLOYEE_ID);
        givenEmployeeOfRestaurant();
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(userClientPort.getUserPhone(CLIENT_ID)).thenReturn("+573001234567");
        when(pinGeneratorPort.generatePin()).thenReturn("123456");
        when(orderPersistencePort.updateOrder(order)).thenReturn(order);

        OrderModel result = orderStatusUseCase.markOrderReady(ORDER_ID, EMPLOYEE_ID);

        assertSame(order, result);
        assertEquals(OrderStatus.READY, result.getStatus());
        assertEquals("123456", result.getPin());
        InOrder inOrder = inOrder(userClientPort, orderPersistencePort, notificationPort, traceabilityPort);
        inOrder.verify(userClientPort).getUserPhone(CLIENT_ID);
        inOrder.verify(orderPersistencePort).updateOrder(order);
        inOrder.verify(notificationPort).notifyOrderReady("+573001234567", ORDER_READY_MESSAGE + "123456");
        inOrder.verify(traceabilityPort).registerStateChange(ORDER_ID, CLIENT_ID, RESTAURANT_ID, EMPLOYEE_ID,
                "IN_PREPARATION", "READY");
    }

    @Test
    void markOrderReadyShouldNotRegisterTraceabilityWhenNotificationFails() {
        OrderModel order = storedOrder(RESTAURANT_ID, OrderStatus.IN_PREPARATION);
        order.setEmployeeId(EMPLOYEE_ID);
        givenEmployeeOfRestaurant();
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(userClientPort.getUserPhone(CLIENT_ID)).thenReturn("+573001234567");
        when(pinGeneratorPort.generatePin()).thenReturn("123456");
        when(orderPersistencePort.updateOrder(order)).thenReturn(order);
        doThrow(new MessagingServiceUnavailableException(MESSAGING_SERVICE_UNAVAILABLE_MESSAGE))
                .when(notificationPort).notifyOrderReady(any(), any());

        assertThrows(MessagingServiceUnavailableException.class,
                () -> orderStatusUseCase.markOrderReady(ORDER_ID, EMPLOYEE_ID));

        verifyNoInteractions(traceabilityPort);
    }

    @Test
    void markOrderReadyShouldPropagateTheErrorWhenTraceabilityIsUnavailable() {
        OrderModel order = storedOrder(RESTAURANT_ID, OrderStatus.IN_PREPARATION);
        order.setEmployeeId(EMPLOYEE_ID);
        givenEmployeeOfRestaurant();
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(userClientPort.getUserPhone(CLIENT_ID)).thenReturn("+573001234567");
        when(pinGeneratorPort.generatePin()).thenReturn("123456");
        when(orderPersistencePort.updateOrder(order)).thenReturn(order);
        doThrow(new TraceabilityServiceUnavailableException(TRACEABILITY_SERVICE_UNAVAILABLE_MESSAGE))
                .when(traceabilityPort).registerStateChange(any(), any(), any(), any(), any(), any());

        assertThrows(TraceabilityServiceUnavailableException.class,
                () -> orderStatusUseCase.markOrderReady(ORDER_ID, EMPLOYEE_ID));
    }

    @Test
    void markOrderReadyShouldThrowWhenEmployeeIsNotAssignedToARestaurant() {
        when(employeeRestaurantPersistencePort.findRestaurantIdByEmployeeId(EMPLOYEE_ID))
                .thenReturn(Optional.empty());

        EmployeeNotAssignedException ex = assertThrows(EmployeeNotAssignedException.class,
                () -> orderStatusUseCase.markOrderReady(ORDER_ID, EMPLOYEE_ID));

        assertEquals(EMPLOYEE_NOT_ASSIGNED_MESSAGE, ex.getMessage());
        verifyNoInteractions(orderPersistencePort, userClientPort, pinGeneratorPort, notificationPort);
    }

    @Test
    void markOrderReadyShouldThrowWhenOrderDoesNotExist() {
        givenEmployeeOfRestaurant();
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.empty());

        OrderNotFoundException ex = assertThrows(OrderNotFoundException.class,
                () -> orderStatusUseCase.markOrderReady(ORDER_ID, EMPLOYEE_ID));

        assertEquals(ORDER_NOT_FOUND_MESSAGE, ex.getMessage());
        verify(orderPersistencePort, never()).updateOrder(any());
        verifyNoInteractions(traceabilityPort);
        verifyNoInteractions(userClientPort, pinGeneratorPort, notificationPort);
    }

    @Test
    void markOrderReadyShouldThrowWhenOrderBelongsToAnotherRestaurant() {
        givenEmployeeOfRestaurant();
        when(orderPersistencePort.findById(ORDER_ID))
                .thenReturn(Optional.of(storedOrder(OTHER_RESTAURANT_ID, OrderStatus.IN_PREPARATION)));

        OrderNotFromRestaurantException ex = assertThrows(OrderNotFromRestaurantException.class,
                () -> orderStatusUseCase.markOrderReady(ORDER_ID, EMPLOYEE_ID));

        assertEquals(ORDER_NOT_FROM_EMPLOYEE_RESTAURANT_MESSAGE, ex.getMessage());
        verify(orderPersistencePort, never()).updateOrder(any());
        verifyNoInteractions(traceabilityPort);
        verifyNoInteractions(userClientPort, pinGeneratorPort, notificationPort);
    }

    @Test
    void markOrderReadyShouldThrowWhenOrderIsNotInPreparation() {
        OrderModel order = storedOrder(RESTAURANT_ID, OrderStatus.PENDING);
        order.setEmployeeId(EMPLOYEE_ID);
        givenEmployeeOfRestaurant();
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.of(order));

        InvalidOrderStatusException ex = assertThrows(InvalidOrderStatusException.class,
                () -> orderStatusUseCase.markOrderReady(ORDER_ID, EMPLOYEE_ID));

        assertEquals(ORDER_NOT_IN_PREPARATION_MESSAGE, ex.getMessage());
        verify(orderPersistencePort, never()).updateOrder(any());
        verifyNoInteractions(traceabilityPort);
        verifyNoInteractions(userClientPort, pinGeneratorPort, notificationPort);
    }

    @Test
    void markOrderReadyShouldThrowWhenOrderIsAssignedToAnotherEmployee() {
        OrderModel order = storedOrder(RESTAURANT_ID, OrderStatus.IN_PREPARATION);
        order.setEmployeeId(99L);
        givenEmployeeOfRestaurant();
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.of(order));

        OrderNotAssignedToEmployeeException ex = assertThrows(OrderNotAssignedToEmployeeException.class,
                () -> orderStatusUseCase.markOrderReady(ORDER_ID, EMPLOYEE_ID));

        assertEquals(ORDER_IN_PREPARATION_NOT_ASSIGNED_TO_EMPLOYEE_MESSAGE, ex.getMessage());
        verify(orderPersistencePort, never()).updateOrder(any());
        verifyNoInteractions(traceabilityPort);
        verifyNoInteractions(userClientPort, pinGeneratorPort, notificationPort);
    }

    @Test
    void markOrderDeliveredShouldUpdateStatusToDeliveredWhenPinIsValid() {
        OrderModel order = storedOrder(RESTAURANT_ID, OrderStatus.READY);
        order.setEmployeeId(EMPLOYEE_ID);
        order.setPin("123456");
        givenEmployeeOfRestaurant();
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(orderPersistencePort.updateOrder(order)).thenReturn(order);

        OrderModel result = orderStatusUseCase.markOrderDelivered(ORDER_ID, EMPLOYEE_ID, "123456");

        assertSame(order, result);
        assertEquals(OrderStatus.DELIVERED, result.getStatus());
        InOrder inOrder = inOrder(orderValidator, orderPersistencePort);
        inOrder.verify(orderValidator).validatePinOrder(order, "123456");
        inOrder.verify(orderPersistencePort).updateOrder(order);
        verify(traceabilityPort).registerStateChange(ORDER_ID, CLIENT_ID, RESTAURANT_ID, EMPLOYEE_ID,
                "READY", "DELIVERED");
    }

    @Test
    void markOrderDeliveredShouldThrowWhenEmployeeIsNotAssignedToARestaurant() {
        when(employeeRestaurantPersistencePort.findRestaurantIdByEmployeeId(EMPLOYEE_ID))
                .thenReturn(Optional.empty());

        EmployeeNotAssignedException ex = assertThrows(EmployeeNotAssignedException.class,
                () -> orderStatusUseCase.markOrderDelivered(ORDER_ID, EMPLOYEE_ID, "123456"));

        assertEquals(EMPLOYEE_NOT_ASSIGNED_MESSAGE, ex.getMessage());
        verifyNoInteractions(orderPersistencePort, orderValidator);
    }

    @Test
    void markOrderDeliveredShouldThrowWhenOrderDoesNotExist() {
        givenEmployeeOfRestaurant();
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.empty());

        OrderNotFoundException ex = assertThrows(OrderNotFoundException.class,
                () -> orderStatusUseCase.markOrderDelivered(ORDER_ID, EMPLOYEE_ID, "123456"));

        assertEquals(ORDER_NOT_FOUND_MESSAGE, ex.getMessage());
        verify(orderPersistencePort, never()).updateOrder(any());
        verifyNoInteractions(traceabilityPort);
        verifyNoInteractions(orderValidator);
    }

    @Test
    void markOrderDeliveredShouldThrowWhenOrderBelongsToAnotherRestaurant() {
        givenEmployeeOfRestaurant();
        when(orderPersistencePort.findById(ORDER_ID))
                .thenReturn(Optional.of(storedOrder(OTHER_RESTAURANT_ID, OrderStatus.READY)));

        OrderNotFromRestaurantException ex = assertThrows(OrderNotFromRestaurantException.class,
                () -> orderStatusUseCase.markOrderDelivered(ORDER_ID, EMPLOYEE_ID, "123456"));

        assertEquals(ORDER_NOT_FROM_EMPLOYEE_RESTAURANT_MESSAGE, ex.getMessage());
        verify(orderPersistencePort, never()).updateOrder(any());
        verifyNoInteractions(traceabilityPort);
        verifyNoInteractions(orderValidator);
    }

    @Test
    void markOrderDeliveredShouldThrowWhenOrderIsNotReady() {
        OrderModel order = storedOrder(RESTAURANT_ID, OrderStatus.IN_PREPARATION);
        order.setEmployeeId(EMPLOYEE_ID);
        givenEmployeeOfRestaurant();
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.of(order));

        InvalidOrderStatusException ex = assertThrows(InvalidOrderStatusException.class,
                () -> orderStatusUseCase.markOrderDelivered(ORDER_ID, EMPLOYEE_ID, "123456"));

        assertEquals(ORDER_NOT_READY_MESSAGE, ex.getMessage());
        verify(orderPersistencePort, never()).updateOrder(any());
        verifyNoInteractions(traceabilityPort);
        verifyNoInteractions(orderValidator);
    }

    @Test
    void markOrderDeliveredShouldThrowWhenOrderIsAssignedToAnotherEmployee() {
        OrderModel order = storedOrder(RESTAURANT_ID, OrderStatus.READY);
        order.setEmployeeId(99L);
        givenEmployeeOfRestaurant();
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.of(order));

        OrderNotAssignedToEmployeeException ex = assertThrows(OrderNotAssignedToEmployeeException.class,
                () -> orderStatusUseCase.markOrderDelivered(ORDER_ID, EMPLOYEE_ID, "123456"));

        assertEquals(ORDER_READY_NOT_ASSIGNED_TO_EMPLOYEE_MESSAGE, ex.getMessage());
        verify(orderPersistencePort, never()).updateOrder(any());
        verifyNoInteractions(traceabilityPort);
        verifyNoInteractions(orderValidator);
    }

    @Test
    void markOrderDeliveredShouldThrowWhenPinIsInvalid() {
        OrderModel order = storedOrder(RESTAURANT_ID, OrderStatus.READY);
        order.setEmployeeId(EMPLOYEE_ID);
        order.setPin("123456");
        givenEmployeeOfRestaurant();
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.of(order));
        doThrow(new InvalidOrderPinException(INVALID_ORDER_PIN_MESSAGE))
                .when(orderValidator).validatePinOrder(order, "999999");

        InvalidOrderPinException ex = assertThrows(InvalidOrderPinException.class,
                () -> orderStatusUseCase.markOrderDelivered(ORDER_ID, EMPLOYEE_ID, "999999"));

        assertEquals(INVALID_ORDER_PIN_MESSAGE, ex.getMessage());
        assertEquals(OrderStatus.READY, order.getStatus());
        verify(orderPersistencePort, never()).updateOrder(any());
        verifyNoInteractions(traceabilityPort);
    }

    @Test
    void cancelOrderShouldUpdateStatusToCancelledWhenOrderIsPendingAndBelongsToClient() {
        OrderModel order = storedOrder(RESTAURANT_ID, OrderStatus.PENDING);
        order.setClientId(CLIENT_ID);
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(orderPersistencePort.updateOrder(order)).thenReturn(order);

        OrderModel result = orderStatusUseCase.cancelOrder(ORDER_ID, CLIENT_ID);

        assertSame(order, result);
        assertEquals(OrderStatus.CANCELLED, result.getStatus());
        verify(orderPersistencePort).updateOrder(order);
        verify(traceabilityPort).registerStateChange(ORDER_ID, CLIENT_ID, RESTAURANT_ID, null,
                "PENDING", "CANCELLED");
    }

    @Test
    void cancelOrderShouldThrowWhenOrderDoesNotExist() {
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.empty());

        OrderNotFoundException ex = assertThrows(OrderNotFoundException.class,
                () -> orderStatusUseCase.cancelOrder(ORDER_ID, CLIENT_ID));

        assertEquals(ORDER_NOT_FOUND_MESSAGE, ex.getMessage());
        verify(orderPersistencePort, never()).updateOrder(any());
        verifyNoInteractions(traceabilityPort);
    }

    @Test
    void cancelOrderShouldThrowWhenOrderBelongsToAnotherClient() {
        OrderModel order = storedOrder(RESTAURANT_ID, OrderStatus.PENDING);
        order.setClientId(99L);
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.of(order));

        OrderNotFromClientException ex = assertThrows(OrderNotFromClientException.class,
                () -> orderStatusUseCase.cancelOrder(ORDER_ID, CLIENT_ID));

        assertEquals(ORDER_NOT_FROM_CLIENT_MESSAGE, ex.getMessage());
        assertEquals(OrderStatus.PENDING, order.getStatus());
        verify(orderPersistencePort, never()).updateOrder(any());
        verifyNoInteractions(traceabilityPort);
    }

    @Test
    void cancelOrderShouldThrowWhenOrderIsInPreparation() {
        OrderModel order = storedOrder(RESTAURANT_ID, OrderStatus.IN_PREPARATION);
        order.setClientId(CLIENT_ID);
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.of(order));

        InvalidOrderStatusException ex = assertThrows(InvalidOrderStatusException.class,
                () -> orderStatusUseCase.cancelOrder(ORDER_ID, CLIENT_ID));

        assertEquals(ORDER_CANNOT_BE_CANCELLED_MESSAGE, ex.getMessage());
        assertEquals(OrderStatus.IN_PREPARATION, order.getStatus());
        verify(orderPersistencePort, never()).updateOrder(any());
        verifyNoInteractions(traceabilityPort);
    }

    @Test
    void cancelOrderShouldThrowWhenOrderIsReady() {
        OrderModel order = storedOrder(RESTAURANT_ID, OrderStatus.READY);
        order.setClientId(CLIENT_ID);
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.of(order));

        InvalidOrderStatusException ex = assertThrows(InvalidOrderStatusException.class,
                () -> orderStatusUseCase.cancelOrder(ORDER_ID, CLIENT_ID));

        assertEquals(ORDER_CANNOT_BE_CANCELLED_MESSAGE, ex.getMessage());
        assertEquals(OrderStatus.READY, order.getStatus());
        verify(orderPersistencePort, never()).updateOrder(any());
        verifyNoInteractions(traceabilityPort);
    }

    @Test
    void cancelOrderShouldThrowWhenOrderIsDelivered() {
        OrderModel order = storedOrder(RESTAURANT_ID, OrderStatus.DELIVERED);
        order.setClientId(CLIENT_ID);
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.of(order));

        InvalidOrderStatusException ex = assertThrows(InvalidOrderStatusException.class,
                () -> orderStatusUseCase.cancelOrder(ORDER_ID, CLIENT_ID));

        assertEquals(ORDER_CANNOT_BE_CANCELLED_MESSAGE, ex.getMessage());
        assertEquals(OrderStatus.DELIVERED, order.getStatus());
        verify(orderPersistencePort, never()).updateOrder(any());
        verifyNoInteractions(traceabilityPort);
    }

    @Test
    void cancelOrderShouldThrowWhenOrderIsAlreadyCancelled() {
        OrderModel order = storedOrder(RESTAURANT_ID, OrderStatus.CANCELLED);
        order.setClientId(CLIENT_ID);
        when(orderPersistencePort.findById(ORDER_ID)).thenReturn(Optional.of(order));

        InvalidOrderStatusException ex = assertThrows(InvalidOrderStatusException.class,
                () -> orderStatusUseCase.cancelOrder(ORDER_ID, CLIENT_ID));

        assertEquals(ORDER_CANNOT_BE_CANCELLED_MESSAGE, ex.getMessage());
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        verify(orderPersistencePort, never()).updateOrder(any());
        verifyNoInteractions(traceabilityPort);
    }
}
