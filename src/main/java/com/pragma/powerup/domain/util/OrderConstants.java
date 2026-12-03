package com.pragma.powerup.domain.util;

public class OrderConstants {

    private OrderConstants() {
    }

    public static final String DISHES_REQUIRED_MESSAGE =
            "The order must contain at least one dish";

    public static final String QUANTITY_INVALID_MESSAGE =
            "The quantity of each dish must be an integer greater than 0";

    public static final String DUPLICATED_DISH_MESSAGE =
            "Each dish can only appear once in the order";

    public static final String ORDER_IN_PROGRESS_MESSAGE =
            "The client already has an order in progress";

    public static final String DISH_NOT_FROM_RESTAURANT_MESSAGE =
            "All dishes must belong to the restaurant of the order";

    public static final String DISH_NOT_AVAILABLE_MESSAGE =
            "The order contains a dish that is not available";

    public static final String STATUS_REQUIRED_MESSAGE =
            "The order status is required";

    public static final String ORDER_NOT_FOUND_MESSAGE =
            "The order does not exist";

    public static final String ORDER_NOT_FROM_EMPLOYEE_RESTAURANT_MESSAGE =
            "The order does not belong to the restaurant of the employee";

    public static final String ORDER_NOT_PENDING_MESSAGE =
            "Only pending orders can be assigned";

    public static final String ORDER_NOT_IN_PREPARATION_MESSAGE =
            "Only orders in preparation can be marked as ready";

    public static final String MESSAGING_SERVICE_UNAVAILABLE_MESSAGE =
            "The messaging service is currently unavailable, please try again later";

    public static final String ORDER_READY_MESSAGE = "Your order is ready. Your pickup PIN is: ";

    public static final String ORDER_IN_PREPARATION_NOT_ASSIGNED_TO_EMPLOYEE_MESSAGE =
            "Only the employee assigned to the order can mark it as ready";

    public static final String ORDER_NOT_READY_MESSAGE =
            "Only orders ready can be marked as delivered";

    public static final String INVALID_ORDER_PIN_MESSAGE =
            "The security PIN is invalid";

    public static final String ORDER_READY_NOT_ASSIGNED_TO_EMPLOYEE_MESSAGE =
            "Only the employee assigned to the order can mark it as delivered";

    public static final String ORDER_NOT_FROM_CLIENT_MESSAGE =
            "Only the client who placed the order can cancel it";

    public static final String ORDER_CANNOT_BE_CANCELLED_MESSAGE =
            "Lo sentimos, tu pedido ya está en preparación y no puede cancelarse";

    public static final String TRACEABILITY_SERVICE_UNAVAILABLE_MESSAGE =
            "Traceability service is unavailable, please try again later";
}
