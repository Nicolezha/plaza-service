package com.pragma.powerup.infrastructure.out.feign;

import com.pragma.powerup.domain.exception.TraceabilityServiceUnavailableException;
import com.pragma.powerup.infrastructure.out.feign.adapter.TraceabilityFeignAdapter;
import com.pragma.powerup.infrastructure.out.feign.dto.request.TraceabilityRequestDto;
import feign.FeignException;
import feign.RetryableException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.pragma.powerup.domain.util.OrderConstants.TRACEABILITY_SERVICE_UNAVAILABLE_MESSAGE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TraceabilityFeignAdapterTest {

    private static final Long ORDER_ID = 100L;
    private static final Long CLIENT_ID = 7L;
    private static final Long RESTAURANT_ID = 10L;
    private static final Long EMPLOYEE_ID = 30L;

    @Mock
    private ITraceabilityFeignClient traceabilityFeignClient;

    @InjectMocks
    private TraceabilityFeignAdapter traceabilityFeignAdapter;

    @Test
    void registerStateChangeShouldSendTheRequestThroughFeignClient() {
        traceabilityFeignAdapter.registerStateChange(ORDER_ID, CLIENT_ID, RESTAURANT_ID, EMPLOYEE_ID,
                "PENDING", "IN_PREPARATION");

        ArgumentCaptor<TraceabilityRequestDto> captor = ArgumentCaptor.forClass(TraceabilityRequestDto.class);
        verify(traceabilityFeignClient).saveTraceability(captor.capture());
        TraceabilityRequestDto sent = captor.getValue();
        assertEquals(ORDER_ID, sent.getOrderId());
        assertEquals(CLIENT_ID, sent.getClientId());
        assertEquals(RESTAURANT_ID, sent.getRestaurantId());
        assertEquals(EMPLOYEE_ID, sent.getEmployeeId());
        assertEquals("PENDING", sent.getPreviousStatus());
        assertEquals("IN_PREPARATION", sent.getNewStatus());
    }

    @Test
    void registerStateChangeShouldAllowNullEmployeeAndPreviousStatus() {
        traceabilityFeignAdapter.registerStateChange(ORDER_ID, CLIENT_ID, RESTAURANT_ID, null,
                null, "PENDING");

        ArgumentCaptor<TraceabilityRequestDto> captor = ArgumentCaptor.forClass(TraceabilityRequestDto.class);
        verify(traceabilityFeignClient).saveTraceability(captor.capture());
        assertNull(captor.getValue().getEmployeeId());
        assertNull(captor.getValue().getPreviousStatus());
        assertEquals("PENDING", captor.getValue().getNewStatus());
    }

    @Test
    void registerStateChangeShouldThrowServiceUnavailableWhenClientFails() {
        doThrow(mock(FeignException.class))
                .when(traceabilityFeignClient).saveTraceability(any(TraceabilityRequestDto.class));

        TraceabilityServiceUnavailableException ex = assertThrows(TraceabilityServiceUnavailableException.class,
                () -> traceabilityFeignAdapter.registerStateChange(ORDER_ID, CLIENT_ID, RESTAURANT_ID,
                        EMPLOYEE_ID, "PENDING", "IN_PREPARATION"));

        assertEquals(TRACEABILITY_SERVICE_UNAVAILABLE_MESSAGE, ex.getMessage());
    }

    @Test
    void registerStateChangeShouldThrowServiceUnavailableWhenConnectionFails() {
        doThrow(mock(RetryableException.class))
                .when(traceabilityFeignClient).saveTraceability(any(TraceabilityRequestDto.class));

        TraceabilityServiceUnavailableException ex = assertThrows(TraceabilityServiceUnavailableException.class,
                () -> traceabilityFeignAdapter.registerStateChange(ORDER_ID, CLIENT_ID, RESTAURANT_ID,
                        EMPLOYEE_ID, "PENDING", "IN_PREPARATION"));

        assertEquals(TRACEABILITY_SERVICE_UNAVAILABLE_MESSAGE, ex.getMessage());
    }
}
