package com.pragma.powerup.infrastructure.input.rest;

import com.pragma.powerup.application.dto.request.DeliverOrderRequestDto;
import com.pragma.powerup.application.dto.request.OrderRequestDto;
import com.pragma.powerup.application.dto.request.PageRequestDto;
import com.pragma.powerup.application.dto.response.OrderResponseDto;
import com.pragma.powerup.application.dto.response.PageResponseDto;
import com.pragma.powerup.application.handler.IOrderHandler;
import com.pragma.powerup.domain.model.OrderStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/order")
@RequiredArgsConstructor
public class OrderRestController {

    private final IOrderHandler orderHandler;

    @Operation(summary = "Place a new order")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Order created with status PENDING", content = @Content),
            @ApiResponse(responseCode = "400", description = "Invalid data or dishes not from the restaurant", content = @Content),
            @ApiResponse(responseCode = "403", description = "Only clients can place orders", content = @Content),
            @ApiResponse(responseCode = "404", description = "Restaurant or dish not found", content = @Content),
            @ApiResponse(responseCode = "409", description = "The client already has an order in progress", content = @Content)
    })
    @PostMapping
    public ResponseEntity<Void> createOrder(@Valid @RequestBody OrderRequestDto orderRequestDto,
                                            Authentication authentication) {
        Long clientId = (Long) authentication.getDetails();
        orderHandler.createOrder(orderRequestDto, clientId);
        return new ResponseEntity<>(HttpStatus.CREATED);
    }

    @Operation(summary = "List the orders of the employee's restaurant filtered by status, paginated")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Orders page returned"),
            @ApiResponse(responseCode = "400", description = "Invalid status, page or size", content = @Content),
            @ApiResponse(responseCode = "403", description = "Only employees assigned to a restaurant can list orders", content = @Content)
    })
    @GetMapping
    public ResponseEntity<PageResponseDto<OrderResponseDto>> getOrdersByStatus(
            @RequestParam OrderStatus status,
            @ParameterObject PageRequestDto pageRequest,
            Authentication authentication) {
        Long employeeId = (Long) authentication.getDetails();
        return ResponseEntity.ok(orderHandler.getOrdersByStatus(status, employeeId, pageRequest));
    }

    @Operation(summary = "Assign the order to the authenticated employee and set it IN_PREPARATION")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Order assigned and in preparation"),
            @ApiResponse(responseCode = "403", description = "Employee without restaurant or order from another restaurant", content = @Content),
            @ApiResponse(responseCode = "404", description = "Order not found", content = @Content),
            @ApiResponse(responseCode = "409", description = "The order is not pending", content = @Content)
    })
    @PatchMapping("/{orderId}/assign")
    public ResponseEntity<OrderResponseDto> assignOrder(@PathVariable Long orderId,
                                                        Authentication authentication) {
        Long employeeId = (Long) authentication.getDetails();
        return ResponseEntity.ok(orderHandler.assignOrder(orderId, employeeId));
    }

    @Operation(summary = "Mark an order in preparation as READY and notify the client via SMS")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Order marked as ready and client notified"),
            @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token", content = @Content),
            @ApiResponse(responseCode = "403", description = "Employee without restaurant, order from another restaurant, or order assigned to another employee", content = @Content),
            @ApiResponse(responseCode = "404", description = "Order or client not found", content = @Content),
            @ApiResponse(responseCode = "409", description = "The order is not in preparation", content = @Content),
            @ApiResponse(responseCode = "503", description = "User service or messaging service unavailable", content = @Content)
    })
    @PatchMapping("/{orderId}/ready")
    public ResponseEntity<OrderResponseDto> markOrderReady(@PathVariable Long orderId,
                                                           Authentication authentication) {
        Long employeeId = (Long) authentication.getDetails();
        return ResponseEntity.ok(orderHandler.markOrderReady(orderId, employeeId));
    }

    @Operation(summary = "Mark an order ready as DELIVERED")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Order marked as delivered"),
            @ApiResponse(responseCode = "400", description = "Invalid or missing PIN", content = @Content),
            @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token", content = @Content),
            @ApiResponse(responseCode = "403", description = "Employee without restaurant, order from another restaurant, or order assigned to another employee", content = @Content),
            @ApiResponse(responseCode = "404", description = "Order not found", content = @Content),
            @ApiResponse(responseCode = "409", description = "The order is not ready", content = @Content)

    })
    @PatchMapping("/{orderId}/delivered")
    public ResponseEntity<OrderResponseDto> markOrderDelivered(@PathVariable Long orderId, Authentication authentication,
                                                               @Valid @RequestBody DeliverOrderRequestDto deliverOrderRequestDto){

        Long employeeId = (Long) authentication.getDetails();

        return ResponseEntity.ok(orderHandler.markOrderDelivered(orderId, employeeId, deliverOrderRequestDto.getPin()));
    }

    @Operation(summary = "Cancel a pending order placed by the authenticated client")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Order cancelled"),
            @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token", content = @Content),
            @ApiResponse(responseCode = "403", description = "Only the client who placed the order can cancel it", content = @Content),
            @ApiResponse(responseCode = "404", description = "Order not found", content = @Content),
            @ApiResponse(responseCode = "409", description = "The order is not pending and cannot be cancelled", content = @Content)
    })
    @PatchMapping("/{orderId}/cancel")
    public ResponseEntity<OrderResponseDto> cancelOrder(@PathVariable Long orderId,
                                                        Authentication authentication) {
        Long clientId = (Long) authentication.getDetails();
        return ResponseEntity.ok(orderHandler.cancelOrder(orderId, clientId));
    }
}
