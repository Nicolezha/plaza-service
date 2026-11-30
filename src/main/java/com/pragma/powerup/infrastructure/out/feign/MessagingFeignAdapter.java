package com.pragma.powerup.infrastructure.out.feign;

import com.pragma.powerup.domain.exception.MessagingServiceUnavailableException;
import com.pragma.powerup.domain.spi.INotificationPort;
import feign.FeignException;
import lombok.RequiredArgsConstructor;

import static com.pragma.powerup.domain.util.OrderConstants.MESSAGING_SERVICE_UNAVAILABLE_MESSAGE;

@RequiredArgsConstructor
public class MessagingFeignAdapter implements INotificationPort {

    private final IMessagingFeignClient messagingFeignClient;

    @Override
    public void notifyOrderReady(String phone, String message) {
        SmsRequestDto smsRequest = new SmsRequestDto(phone, message);

        try {
            messagingFeignClient.sendSms(smsRequest);
        } catch (FeignException e) {
            throw new MessagingServiceUnavailableException(MESSAGING_SERVICE_UNAVAILABLE_MESSAGE);
        }
    }
}
