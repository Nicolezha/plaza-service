package com.pragma.powerup.infrastructure.out.feign;

import com.pragma.powerup.domain.exception.MessagingServiceUnavailableException;
import com.pragma.powerup.infrastructure.out.feign.adapter.MessagingFeignAdapter;
import com.pragma.powerup.infrastructure.out.feign.dto.request.SmsRequestDto;
import feign.FeignException;
import feign.RetryableException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.pragma.powerup.domain.util.OrderConstants.MESSAGING_SERVICE_UNAVAILABLE_MESSAGE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MessagingFeignAdapterTest {

    private static final String PHONE = "+573001234567";
    private static final String MESSAGE = "Your order is ready. Your pickup PIN is: 123456";

    @Mock
    private IMessagingFeignClient messagingFeignClient;

    @InjectMocks
    private MessagingFeignAdapter messagingFeignAdapter;

    @Test
    void notifyOrderReadyShouldSendSmsRequestThroughFeignClient() {
        messagingFeignAdapter.notifyOrderReady(PHONE, MESSAGE);

        ArgumentCaptor<SmsRequestDto> captor = ArgumentCaptor.forClass(SmsRequestDto.class);
        verify(messagingFeignClient).sendSms(captor.capture());
        assertEquals(PHONE, captor.getValue().getPhone());
        assertEquals(MESSAGE, captor.getValue().getMessage());
    }

    @Test
    void notifyOrderReadyShouldThrowServiceUnavailableWhenClientFails() {
        doThrow(mock(FeignException.class))
                .when(messagingFeignClient).sendSms(any(SmsRequestDto.class));

        MessagingServiceUnavailableException ex = assertThrows(MessagingServiceUnavailableException.class,
                () -> messagingFeignAdapter.notifyOrderReady(PHONE, MESSAGE));

        assertEquals(MESSAGING_SERVICE_UNAVAILABLE_MESSAGE, ex.getMessage());
    }

    @Test
    void notifyOrderReadyShouldThrowServiceUnavailableWhenConnectionFails() {
        doThrow(mock(RetryableException.class))
                .when(messagingFeignClient).sendSms(any(SmsRequestDto.class));

        MessagingServiceUnavailableException ex = assertThrows(MessagingServiceUnavailableException.class,
                () -> messagingFeignAdapter.notifyOrderReady(PHONE, MESSAGE));

        assertEquals(MESSAGING_SERVICE_UNAVAILABLE_MESSAGE, ex.getMessage());
    }
}
