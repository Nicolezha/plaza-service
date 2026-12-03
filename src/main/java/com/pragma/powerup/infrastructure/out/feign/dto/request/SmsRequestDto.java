package com.pragma.powerup.infrastructure.out.feign.dto.request;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class SmsRequestDto {

    private String phone;
    private String message;
}
