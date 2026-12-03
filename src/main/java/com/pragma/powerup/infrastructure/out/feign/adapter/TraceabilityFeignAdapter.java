package com.pragma.powerup.infrastructure.out.feign.adapter;

import com.pragma.powerup.domain.exception.TraceabilityServiceUnavailableException;
import com.pragma.powerup.domain.spi.ITraceabilityPort;
import com.pragma.powerup.infrastructure.out.feign.ITraceabilityFeignClient;
import com.pragma.powerup.infrastructure.out.feign.dto.request.TraceabilityRequestDto;
import feign.FeignException;
import lombok.RequiredArgsConstructor;

import static com.pragma.powerup.domain.util.OrderConstants.TRACEABILITY_SERVICE_UNAVAILABLE_MESSAGE;

@RequiredArgsConstructor
public class TraceabilityFeignAdapter implements ITraceabilityPort {

    private final ITraceabilityFeignClient traceabilityFeignClient;

    @Override
    public void registerStateChange(Long orderId, Long clientId, Long restaurantId, Long employeeId, String previousStatus, String newStatus) {

        TraceabilityRequestDto requestDto = new TraceabilityRequestDto(orderId, clientId, employeeId,
                restaurantId, previousStatus, newStatus);

        try {
            traceabilityFeignClient.saveTraceability(requestDto);
        } catch (FeignException e) {
            throw new TraceabilityServiceUnavailableException(TRACEABILITY_SERVICE_UNAVAILABLE_MESSAGE);
        }
    }
}
